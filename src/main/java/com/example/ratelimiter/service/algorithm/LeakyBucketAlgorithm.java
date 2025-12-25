package com.example.ratelimiter.service.algorithm;

import com.example.ratelimiter.entity.RateLimitRule;
import com.google.common.util.concurrent.RateLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Service("leakyBucketAlgorithm")
public class LeakyBucketAlgorithm implements RateLimitAlgorithmService {
    
    private static final Logger logger = LoggerFactory.getLogger(LeakyBucketAlgorithm.class);
    
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    
    private final ConcurrentHashMap<String, RateLimiter> rateLimiters = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, LeakyBucketState> bucketStates = new ConcurrentHashMap<>();

    @Override
    public boolean isAllowed(RateLimitRule rule, String key) {
        try {
            RateLimiter rateLimiter = getRateLimiter(rule, key);
            boolean allowed = rateLimiter.tryAcquire(1, 0, TimeUnit.MILLISECONDS);
            
            // Update bucket state
            updateBucketState(rule, key, allowed);
            
            logger.debug("Leaky bucket check for key {}: allowed={}", key, allowed);
            
            return allowed;
        } catch (Exception e) {
            logger.error("Error in leaky bucket algorithm for key: {}", key, e);
            return true; // Fail open
        }
    }

    @Override
    public long getCurrentCount(RateLimitRule rule, String key) {
        try {
            LeakyBucketState state = bucketStates.get(getBucketKey(rule, key));
            if (state == null) {
                return 0;
            }
            
            // Calculate current count based on leak rate
            long elapsedMs = Duration.between(state.lastUpdate, Instant.now()).toMillis();
            double leakRate = getLeakRate(rule);
            long leaked = (long) (elapsedMs * leakRate / 1000.0);
            
            return Math.max(0, state.currentCount - leaked);
        } catch (Exception e) {
            logger.error("Error getting current count for key: {}", key, e);
            return 0;
        }
    }

    @Override
    public long getRemainingCapacity(RateLimitRule rule, String key) {
        try {
            long capacity = getCapacity(rule);
            long currentCount = getCurrentCount(rule, key);
            return Math.max(0, capacity - currentCount);
        } catch (Exception e) {
            logger.error("Error getting remaining capacity for key: {}", key, e);
            return 0;
        }
    }

    @Override
    public long getTimeUntilReset(RateLimitRule rule, String key) {
        try {
            long currentCount = getCurrentCount(rule, key);
            if (currentCount == 0) {
                return 0;
            }
            
            double leakRate = getLeakRate(rule);
            return (long) (currentCount * 1000.0 / leakRate); // milliseconds
        } catch (Exception e) {
            logger.error("Error getting time until reset for key: {}", key, e);
            return 0;
        }
    }

    @Override
    public void reset(RateLimitRule rule, String key) {
        try {
            String bucketKey = getBucketKey(rule, key);
            rateLimiters.remove(bucketKey);
            bucketStates.remove(bucketKey);
            
            // Also clear from Redis if using distributed buckets
            redisTemplate.delete("leaky_bucket:" + bucketKey);
            
            logger.info("Reset leaky bucket for key: {}", key);
        } catch (Exception e) {
            logger.error("Error resetting leaky bucket for key: {}", key, e);
        }
    }

    @Override
    public String getAlgorithmInfo(RateLimitRule rule, String key) {
        try {
            long capacity = getCapacity(rule);
            long currentCount = getCurrentCount(rule, key);
            double leakRate = getLeakRate(rule);
            
            return String.format("LeakyBucket[capacity=%d, current=%d, leakRate=%.2f/sec]", 
                                capacity, currentCount, leakRate);
        } catch (Exception e) {
            logger.error("Error getting algorithm info for key: {}", key, e);
            return "LeakyBucket[error]";
        }
    }

    private RateLimiter getRateLimiter(RateLimitRule rule, String key) {
        String bucketKey = getBucketKey(rule, key);
        
        return rateLimiters.computeIfAbsent(bucketKey, k -> {
            double leakRate = getLeakRate(rule);
            return RateLimiter.create(leakRate);
        });
    }

    private void updateBucketState(RateLimitRule rule, String key, boolean allowed) {
        String bucketKey = getBucketKey(rule, key);
        Instant now = Instant.now();
        
        bucketStates.compute(bucketKey, (k, state) -> {
            if (state == null) {
                state = new LeakyBucketState();
            }
            
            // Calculate leaked amount since last update
            if (state.lastUpdate != null) {
                long elapsedMs = Duration.between(state.lastUpdate, now).toMillis();
                double leakRate = getLeakRate(rule);
                long leaked = (long) (elapsedMs * leakRate / 1000.0);
                state.currentCount = Math.max(0, state.currentCount - leaked);
            }
            
            // Add new request if allowed
            if (allowed) {
                state.currentCount = Math.min(getCapacity(rule), state.currentCount + 1);
            }
            
            state.lastUpdate = now;
            return state;
        });
    }

    private String getBucketKey(RateLimitRule rule, String key) {
        return String.format("leaky_bucket:%d:%s", rule.getId(), key);
    }

    private long getCapacity(RateLimitRule rule) {
        if (rule.getBurstCapacity() > 0) {
            return rule.getBurstCapacity();
        }
        
        // Use the configured limit as capacity
        if (rule.getRequestsPerSecond() > 0) {
            return rule.getRequestsPerSecond() * 10; // 10 seconds worth
        } else if (rule.getRequestsPerMinute() > 0) {
            return rule.getRequestsPerMinute();
        } else if (rule.getRequestsPerHour() > 0) {
            return Math.max(rule.getRequestsPerHour() / 60, 1);
        }
        
        return 50; // Default capacity
    }

    private double getLeakRate(RateLimitRule rule) {
        if (rule.getRequestsPerSecond() > 0) {
            return rule.getRequestsPerSecond();
        } else if (rule.getRequestsPerMinute() > 0) {
            return rule.getRequestsPerMinute() / 60.0;
        } else if (rule.getRequestsPerHour() > 0) {
            return rule.getRequestsPerHour() / 3600.0;
        }
        
        return 5.0; // Default leak rate (5 requests per second)
    }

    public void clearBucket(String key) {
        rateLimiters.remove(key);
        bucketStates.remove(key);
    }

    public void clearAllBuckets() {
        rateLimiters.clear();
        bucketStates.clear();
    }

    public int getBucketCount() {
        return rateLimiters.size();
    }

    private static class LeakyBucketState {
        long currentCount = 0;
        Instant lastUpdate = Instant.now();
    }
}