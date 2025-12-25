package com.example.ratelimiter.service;

import com.example.ratelimiter.entity.RateLimitRule;
import com.example.ratelimiter.entity.RateLimitViolation;
import com.example.ratelimiter.entity.RateLimitMetrics;
import com.example.ratelimiter.enums.RateLimitAlgorithm;
import com.example.ratelimiter.enums.RateLimitScope;
import com.example.ratelimiter.repository.RateLimitRuleRepository;
import com.example.ratelimiter.repository.RateLimitViolationRepository;
import com.example.ratelimiter.repository.RateLimitMetricsRepository;
import com.example.ratelimiter.service.algorithm.RateLimitAlgorithmService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Transactional
public class RateLimitService {
    
    private static final Logger logger = LoggerFactory.getLogger(RateLimitService.class);
    
    @Autowired
    private RateLimitRuleRepository ruleRepository;
    
    @Autowired
    private RateLimitViolationRepository violationRepository;
    
    @Autowired
    private RateLimitMetricsRepository metricsRepository;
    
    @Autowired
    private ApplicationContext applicationContext;
    
    @Value("${rate-limiter.enabled}")
    private boolean rateLimitingEnabled;
    
    @Value("${rate-limiter.monitoring.log-violations}")
    private boolean logViolations;
    
    private final Map<RateLimitAlgorithm, RateLimitAlgorithmService> algorithmServices = new ConcurrentHashMap<>();

    /**
     * Check if a request is allowed based on applicable rate limit rules
     */
    public RateLimitResult checkRateLimit(String userId, String ipAddress, String apiEndpoint, String customKey) {
        if (!rateLimitingEnabled) {
            return RateLimitResult.allowed();
        }
        
        try {
            List<RateLimitRule> applicableRules = ruleRepository.findApplicableRules(userId, ipAddress, apiEndpoint, customKey);
            
            for (RateLimitRule rule : applicableRules) {
                String key = generateKey(rule, userId, ipAddress, apiEndpoint, customKey);
                RateLimitAlgorithmService algorithmService = getAlgorithmService(rule.getAlgorithm());
                
                if (!algorithmService.isAllowed(rule, key)) {
                    // Rate limit exceeded
                    RateLimitResult result = RateLimitResult.blocked(rule, key, algorithmService);
                    
                    // Record violation
                    recordViolation(rule, key, ipAddress, apiEndpoint);
                    
                    // Update metrics
                    updateMetrics(rule, key, false);
                    
                    return result;
                }
            }
            
            // All rules passed, update metrics for allowed request
            for (RateLimitRule rule : applicableRules) {
                String key = generateKey(rule, userId, ipAddress, apiEndpoint, customKey);
                updateMetrics(rule, key, true);
            }
            
            return RateLimitResult.allowed();
            
        } catch (Exception e) {
            logger.error("Error checking rate limit", e);
            return RateLimitResult.allowed(); // Fail open
        }
    }

    /**
     * Check rate limit for a specific scope
     */
    public RateLimitResult checkRateLimit(RateLimitScope scope, String scopeKey, String apiEndpoint) {
        if (!rateLimitingEnabled) {
            return RateLimitResult.allowed();
        }
        
        try {
            List<RateLimitRule> rules = ruleRepository.findByScopeAndScopeKeyAndEnabledTrueOrderByPriorityDesc(scope, scopeKey);
            
            if (apiEndpoint != null) {
                List<RateLimitRule> apiRules = ruleRepository.findByApiEndpointAndEnabledTrueOrderByPriorityDesc(apiEndpoint);
                rules.addAll(apiRules);
            }
            
            for (RateLimitRule rule : rules) {
                String key = generateKey(rule, scopeKey, scopeKey, apiEndpoint, scopeKey);
                RateLimitAlgorithmService algorithmService = getAlgorithmService(rule.getAlgorithm());
                
                if (!algorithmService.isAllowed(rule, key)) {
                    RateLimitResult result = RateLimitResult.blocked(rule, key, algorithmService);
                    recordViolation(rule, key, scopeKey, apiEndpoint);
                    updateMetrics(rule, key, false);
                    return result;
                }
            }
            
            // Update metrics for allowed requests
            for (RateLimitRule rule : rules) {
                String key = generateKey(rule, scopeKey, scopeKey, apiEndpoint, scopeKey);
                updateMetrics(rule, key, true);
            }
            
            return RateLimitResult.allowed();
            
        } catch (Exception e) {
            logger.error("Error checking rate limit for scope: {}", scope, e);
            return RateLimitResult.allowed(); // Fail open
        }
    }

    /**
     * Get rate limit status for a specific key
     */
    public RateLimitStatus getRateLimitStatus(RateLimitRule rule, String key) {
        try {
            RateLimitAlgorithmService algorithmService = getAlgorithmService(rule.getAlgorithm());
            
            return new RateLimitStatus(
                rule,
                key,
                algorithmService.getCurrentCount(rule, key),
                algorithmService.getRemainingCapacity(rule, key),
                algorithmService.getTimeUntilReset(rule, key),
                algorithmService.getAlgorithmInfo(rule, key)
            );
            
        } catch (Exception e) {
            logger.error("Error getting rate limit status for rule: {}, key: {}", rule.getId(), key, e);
            return null;
        }
    }

    /**
     * Reset rate limit for a specific rule and key
     */
    public void resetRateLimit(Long ruleId, String key) {
        try {
            RateLimitRule rule = ruleRepository.findById(ruleId)
                    .orElseThrow(() -> new IllegalArgumentException("Rule not found: " + ruleId));
            
            RateLimitAlgorithmService algorithmService = getAlgorithmService(rule.getAlgorithm());
            algorithmService.reset(rule, key);
            
            logger.info("Reset rate limit for rule: {}, key: {}", ruleId, key);
            
        } catch (Exception e) {
            logger.error("Error resetting rate limit for rule: {}, key: {}", ruleId, key, e);
        }
    }

    @Async
    private void recordViolation(RateLimitRule rule, String key, String ipAddress, String apiEndpoint) {
        if (!logViolations) {
            return;
        }
        
        try {
            RateLimitViolation violation = new RateLimitViolation(rule.getId(), key, apiEndpoint);
            violation.setScope(rule.getScope());
            violation.setAlgorithm(rule.getAlgorithm());
            violation.setIpAddress(ipAddress);
            violation.setRequestPath(apiEndpoint);
            
            // Get current count and limit for context
            RateLimitAlgorithmService algorithmService = getAlgorithmService(rule.getAlgorithm());
            violation.setRequestCount((int) algorithmService.getCurrentCount(rule, key));
            violation.setLimitValue(getLimitValue(rule));
            
            violationRepository.save(violation);
            
            logger.warn("Rate limit violation recorded: rule={}, key={}, endpoint={}", 
                       rule.getId(), key, apiEndpoint);
            
        } catch (Exception e) {
            logger.error("Error recording rate limit violation", e);
        }
    }

    @Async
    private void updateMetrics(RateLimitRule rule, String key, boolean allowed) {
        try {
            // Find or create metrics record
            RateLimitMetrics metrics = metricsRepository
                    .findTopByRuleIdAndClientIdOrderByTimestampDesc(rule.getId(), key)
                    .orElse(new RateLimitMetrics(rule.getId(), key));
            
            // Update metrics
            if (allowed) {
                metrics.incrementAllowedRequests();
            } else {
                metrics.incrementBlockedRequests();
            }
            
            metrics.calculateUtilizationPercentage();
            metrics.setTimestamp(LocalDateTime.now());
            
            metricsRepository.save(metrics);
            
        } catch (Exception e) {
            logger.error("Error updating metrics", e);
        }
    }

    private String generateKey(RateLimitRule rule, String userId, String ipAddress, String apiEndpoint, String customKey) {
        switch (rule.getScope()) {
            case GLOBAL:
                return "global";
            case USER:
                return "user:" + (userId != null ? userId : "anonymous");
            case IP:
                return "ip:" + (ipAddress != null ? ipAddress : "unknown");
            case API:
                return "api:" + (apiEndpoint != null ? apiEndpoint : "unknown");
            case CUSTOM:
                return "custom:" + (customKey != null ? customKey : "default");
            default:
                return "unknown";
        }
    }

    private RateLimitAlgorithmService getAlgorithmService(RateLimitAlgorithm algorithm) {
        return algorithmServices.computeIfAbsent(algorithm, alg -> {
            String beanName = algorithm.name().toLowerCase() + "Algorithm";
            try {
                return applicationContext.getBean(beanName, RateLimitAlgorithmService.class);
            } catch (Exception e) {
                logger.error("Failed to get algorithm service for: {}", algorithm, e);
                // Fallback to token bucket
                return applicationContext.getBean("tokenBucketAlgorithm", RateLimitAlgorithmService.class);
            }
        });
    }

    private int getLimitValue(RateLimitRule rule) {
        if (rule.getRequestsPerSecond() > 0) return rule.getRequestsPerSecond();
        if (rule.getRequestsPerMinute() > 0) return rule.getRequestsPerMinute();
        if (rule.getRequestsPerHour() > 0) return rule.getRequestsPerHour();
        if (rule.getRequestsPerDay() > 0) return rule.getRequestsPerDay();
        return 100; // Default
    }

    // Inner classes for results
    public static class RateLimitResult {
        private final boolean allowed;
        private final RateLimitRule rule;
        private final String key;
        private final long currentCount;
        private final long remainingCapacity;
        private final long timeUntilReset;
        private final String algorithmInfo;

        private RateLimitResult(boolean allowed, RateLimitRule rule, String key, 
                               long currentCount, long remainingCapacity, long timeUntilReset, String algorithmInfo) {
            this.allowed = allowed;
            this.rule = rule;
            this.key = key;
            this.currentCount = currentCount;
            this.remainingCapacity = remainingCapacity;
            this.timeUntilReset = timeUntilReset;
            this.algorithmInfo = algorithmInfo;
        }

        public static RateLimitResult allowed() {
            return new RateLimitResult(true, null, null, 0, 0, 0, null);
        }

        public static RateLimitResult blocked(RateLimitRule rule, String key, RateLimitAlgorithmService algorithmService) {
            return new RateLimitResult(
                false, 
                rule, 
                key,
                algorithmService.getCurrentCount(rule, key),
                algorithmService.getRemainingCapacity(rule, key),
                algorithmService.getTimeUntilReset(rule, key),
                algorithmService.getAlgorithmInfo(rule, key)
            );
        }

        // Getters
        public boolean isAllowed() { return allowed; }
        public RateLimitRule getRule() { return rule; }
        public String getKey() { return key; }
        public long getCurrentCount() { return currentCount; }
        public long getRemainingCapacity() { return remainingCapacity; }
        public long getTimeUntilReset() { return timeUntilReset; }
        public String getAlgorithmInfo() { return algorithmInfo; }
    }

    public static class RateLimitStatus {
        private final RateLimitRule rule;
        private final String key;
        private final long currentCount;
        private final long remainingCapacity;
        private final long timeUntilReset;
        private final String algorithmInfo;

        public RateLimitStatus(RateLimitRule rule, String key, long currentCount, 
                              long remainingCapacity, long timeUntilReset, String algorithmInfo) {
            this.rule = rule;
            this.key = key;
            this.currentCount = currentCount;
            this.remainingCapacity = remainingCapacity;
            this.timeUntilReset = timeUntilReset;
            this.algorithmInfo = algorithmInfo;
        }

        // Getters
        public RateLimitRule getRule() { return rule; }
        public String getKey() { return key; }
        public long getCurrentCount() { return currentCount; }
        public long getRemainingCapacity() { return remainingCapacity; }
        public long getTimeUntilReset() { return timeUntilReset; }
        public String getAlgorithmInfo() { return algorithmInfo; }
    }
}