package com.example.ratelimiter.service;

import com.example.ratelimiter.entity.RateLimitRule;
import com.example.ratelimiter.enums.RateLimitAlgorithm;
import com.example.ratelimiter.enums.RateLimitScope;
import com.example.ratelimiter.repository.RateLimitRuleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class RateLimitRuleService {
    
    private static final Logger logger = LoggerFactory.getLogger(RateLimitRuleService.class);
    
    @Autowired
    private RateLimitRuleRepository ruleRepository;

    @Cacheable(value = "rateLimitRules", key = "'all'")
    public List<RateLimitRule> getAllRules() {
        logger.debug("Fetching all rate limit rules");
        return ruleRepository.findAll();
    }

    @Cacheable(value = "rateLimitRules", key = "'enabled'")
    public List<RateLimitRule> getEnabledRules() {
        logger.debug("Fetching enabled rate limit rules");
        return ruleRepository.findByEnabledTrueOrderByPriorityDesc();
    }

    public Page<RateLimitRule> getAllRules(Pageable pageable) {
        logger.debug("Fetching paginated rate limit rules");
        return ruleRepository.findAll(pageable);
    }

    public Optional<RateLimitRule> getRuleById(Long id) {
        logger.debug("Fetching rate limit rule by ID: {}", id);
        return ruleRepository.findById(id);
    }

    public Optional<RateLimitRule> getRuleByName(String name) {
        logger.debug("Fetching rate limit rule by name: {}", name);
        return ruleRepository.findByNameAndEnabled(name, true);
    }

    public List<RateLimitRule> getRulesByScope(RateLimitScope scope) {
        logger.debug("Fetching rate limit rules by scope: {}", scope);
        return ruleRepository.findByScopeAndEnabledTrueOrderByPriorityDesc(scope);
    }

    public List<RateLimitRule> getRulesByApiEndpoint(String apiEndpoint) {
        logger.debug("Fetching rate limit rules by API endpoint: {}", apiEndpoint);
        return ruleRepository.findByApiEndpointAndEnabledTrueOrderByPriorityDesc(apiEndpoint);
    }

    @CacheEvict(value = "rateLimitRules", allEntries = true)
    public RateLimitRule createRule(RateLimitRule rule) {
        logger.info("Creating new rate limit rule: {}", rule.getName());
        
        validateRule(rule);
        rule.setCreatedAt(LocalDateTime.now());
        rule.setUpdatedAt(LocalDateTime.now());
        
        RateLimitRule savedRule = ruleRepository.save(rule);
        logger.info("Created rate limit rule with ID: {}", savedRule.getId());
        
        return savedRule;
    }

    @CacheEvict(value = "rateLimitRules", allEntries = true)
    public RateLimitRule updateRule(Long id, RateLimitRule updatedRule) {
        logger.info("Updating rate limit rule: {}", id);
        
        RateLimitRule existingRule = ruleRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Rule not found: " + id));
        
        validateRule(updatedRule);
        
        // Update fields
        existingRule.setName(updatedRule.getName());
        existingRule.setDescription(updatedRule.getDescription());
        existingRule.setScope(updatedRule.getScope());
        existingRule.setScopeKey(updatedRule.getScopeKey());
        existingRule.setApiEndpoint(updatedRule.getApiEndpoint());
        existingRule.setAlgorithm(updatedRule.getAlgorithm());
        existingRule.setRequestsPerSecond(updatedRule.getRequestsPerSecond());
        existingRule.setRequestsPerMinute(updatedRule.getRequestsPerMinute());
        existingRule.setRequestsPerHour(updatedRule.getRequestsPerHour());
        existingRule.setRequestsPerDay(updatedRule.getRequestsPerDay());
        existingRule.setBurstCapacity(updatedRule.getBurstCapacity());
        existingRule.setWindowSizeSeconds(updatedRule.getWindowSizeSeconds());
        existingRule.setEnabled(updatedRule.getEnabled());
        existingRule.setPriority(updatedRule.getPriority());
        existingRule.setUpdatedAt(LocalDateTime.now());
        existingRule.setUpdatedBy(updatedRule.getUpdatedBy());
        
        RateLimitRule savedRule = ruleRepository.save(existingRule);
        logger.info("Updated rate limit rule: {}", savedRule.getId());
        
        return savedRule;
    }

    @CacheEvict(value = "rateLimitRules", allEntries = true)
    public void deleteRule(Long id) {
        logger.info("Deleting rate limit rule: {}", id);
        
        if (!ruleRepository.existsById(id)) {
            throw new IllegalArgumentException("Rule not found: " + id);
        }
        
        ruleRepository.deleteById(id);
        logger.info("Deleted rate limit rule: {}", id);
    }

    @CacheEvict(value = "rateLimitRules", allEntries = true)
    public RateLimitRule enableRule(Long id) {
        logger.info("Enabling rate limit rule: {}", id);
        
        RateLimitRule rule = ruleRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Rule not found: " + id));
        
        rule.setEnabled(true);
        rule.setUpdatedAt(LocalDateTime.now());
        
        return ruleRepository.save(rule);
    }

    @CacheEvict(value = "rateLimitRules", allEntries = true)
    public RateLimitRule disableRule(Long id) {
        logger.info("Disabling rate limit rule: {}", id);
        
        RateLimitRule rule = ruleRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Rule not found: " + id));
        
        rule.setEnabled(false);
        rule.setUpdatedAt(LocalDateTime.now());
        
        return ruleRepository.save(rule);
    }

    public RateLimitRule createDefaultRule(String name, RateLimitScope scope, RateLimitAlgorithm algorithm, 
                                          int requestsPerMinute) {
        RateLimitRule rule = new RateLimitRule(name, scope, algorithm);
        rule.setRequestsPerMinute(requestsPerMinute);
        rule.setWindowSizeSeconds(60);
        rule.setBurstCapacity(requestsPerMinute * 2);
        rule.setPriority(0);
        
        return createRule(rule);
    }

    public List<RateLimitRule> createDefaultRules() {
        logger.info("Creating default rate limit rules");
        
        List<RateLimitRule> defaultRules = List.of(
            createDefaultGlobalRule(),
            createDefaultUserRule(),
            createDefaultIpRule(),
            createDefaultApiRule()
        );
        
        logger.info("Created {} default rate limit rules", defaultRules.size());
        return defaultRules;
    }

    private RateLimitRule createDefaultGlobalRule() {
        RateLimitRule rule = new RateLimitRule("Global Rate Limit", RateLimitScope.GLOBAL, RateLimitAlgorithm.TOKEN_BUCKET);
        rule.setDescription("Global rate limit for all requests");
        rule.setRequestsPerSecond(1000);
        rule.setRequestsPerMinute(10000);
        rule.setRequestsPerHour(100000);
        rule.setBurstCapacity(2000);
        rule.setPriority(1);
        return createRule(rule);
    }

    private RateLimitRule createDefaultUserRule() {
        RateLimitRule rule = new RateLimitRule("User Rate Limit", RateLimitScope.USER, RateLimitAlgorithm.TOKEN_BUCKET);
        rule.setDescription("Rate limit per authenticated user");
        rule.setRequestsPerSecond(10);
        rule.setRequestsPerMinute(100);
        rule.setRequestsPerHour(1000);
        rule.setBurstCapacity(20);
        rule.setPriority(5);
        return createRule(rule);
    }

    private RateLimitRule createDefaultIpRule() {
        RateLimitRule rule = new RateLimitRule("IP Rate Limit", RateLimitScope.IP, RateLimitAlgorithm.SLIDING_WINDOW_COUNTER);
        rule.setDescription("Rate limit per IP address");
        rule.setRequestsPerSecond(5);
        rule.setRequestsPerMinute(50);
        rule.setRequestsPerHour(500);
        rule.setBurstCapacity(10);
        rule.setPriority(3);
        return createRule(rule);
    }

    private RateLimitRule createDefaultApiRule() {
        RateLimitRule rule = new RateLimitRule("API Rate Limit", RateLimitScope.API, RateLimitAlgorithm.FIXED_WINDOW);
        rule.setDescription("Rate limit for sensitive API endpoints");
        rule.setApiEndpoint("/api/auth/*");
        rule.setRequestsPerMinute(5);
        rule.setRequestsPerHour(20);
        rule.setWindowSizeSeconds(60);
        rule.setPriority(10);
        return createRule(rule);
    }

    private void validateRule(RateLimitRule rule) {
        if (rule.getName() == null || rule.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Rule name is required");
        }
        
        if (rule.getScope() == null) {
            throw new IllegalArgumentException("Rule scope is required");
        }
        
        if (rule.getAlgorithm() == null) {
            throw new IllegalArgumentException("Rule algorithm is required");
        }
        
        // Validate that at least one rate limit is set
        if (rule.getRequestsPerSecond() <= 0 && 
            rule.getRequestsPerMinute() <= 0 && 
            rule.getRequestsPerHour() <= 0 && 
            rule.getRequestsPerDay() <= 0) {
            throw new IllegalArgumentException("At least one rate limit must be greater than 0");
        }
        
        // Validate scope-specific requirements
        if (rule.getScope() == RateLimitScope.CUSTOM && 
            (rule.getScopeKey() == null || rule.getScopeKey().trim().isEmpty())) {
            throw new IllegalArgumentException("Scope key is required for custom scope");
        }
        
        if (rule.getScope() == RateLimitScope.API && 
            (rule.getApiEndpoint() == null || rule.getApiEndpoint().trim().isEmpty())) {
            throw new IllegalArgumentException("API endpoint is required for API scope");
        }
        
        // Validate window size for window-based algorithms
        if ((rule.getAlgorithm() == RateLimitAlgorithm.FIXED_WINDOW || 
             rule.getAlgorithm() == RateLimitAlgorithm.SLIDING_WINDOW_LOG || 
             rule.getAlgorithm() == RateLimitAlgorithm.SLIDING_WINDOW_COUNTER) && 
            rule.getWindowSizeSeconds() <= 0) {
            throw new IllegalArgumentException("Window size must be greater than 0 for window-based algorithms");
        }
    }

    public long getEnabledRulesCount() {
        return ruleRepository.countEnabledRules();
    }

    public List<Object[]> getRuleCountByScope() {
        return ruleRepository.countRulesByScope();
    }
}