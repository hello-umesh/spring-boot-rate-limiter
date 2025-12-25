package com.example.ratelimiter.service.algorithm;

import com.example.ratelimiter.entity.RateLimitRule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.TimeUnit;

@Service("fixedWindowAlgorithm")
public class FixedWindowAlgorithm implements RateLimitAlgorithmService {
    
    private static final Logger logger = LoggerFactory.getLogger(FixedWindowAlgorithm.class);
    
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Override
    public boolean isAllowed(RateLimitRule rule, String key) {
        try {
            String windowKey = getWindowKey(rule, key);
            long limit = getLimit(rule);
            long windowSizeSeconds = rule.getWindowSizeSeconds();
            
            // Get current count
            Long currentCount = (Long) redisTemplate.opsForValue().get(windowKey);
            if (currentCount == null) {
                currentCount = 0L;
            }
            
            if (currentCount >= limit) {
                logger.debug("Fixed window limit exceeded for key {}: count={}, limit={}", 
                           key, currentCount, limit);
                return false;
            }
            
            // Increment counter
            Long newCount = redisTemplate.opsForValue().increment(windowKey);
            
            // Set expiration if this is the first request in the window
            if (newCount == 1) {
                redisTemplate.expire(windowKey, windowSizeSeconds, TimeUnit.SECONDS);
            }
            
            logger.debug("Fixed window check for key {}: count={}, limit={}, allowed=true", 
                        key, newCount, limit);
            
            return true;
            
        } catch (Exception e) {
            logger.error("Error in fixed window algorithm for key: {}", key, e);
            return true; // Fail open
        }
    }

    @Override
    public long getCurrentCount(RateLimitRule rule, String key) {
        try {
            String windowKey = getWindowKey(rule, key);
            Long count = (Long) redisTemplate.opsForValue().get(windowKey);
            return count != null ? count : 0;
        } catch (Exception e) {
            logger.error("Error getting current count for key: {}", key, e);
            return 0;
        }
    }

    @Override
    public long getRemainingCapacity(RateLimitRule rule, String key) {
        try {
            long limit = getLimit(rule);
            long currentCount = getCurrentCount(rule, key);
            return Math.max(0, limit - currentCount);
        } catch (Exception e) {
            logger.error("Error getting remaining capacity for key: {}", key, e);
            return 0;
        }
    }

    @Override
    public long getTimeUntilReset(RateLimitRule rule, String key) {
        try {
            String windowKey = getWindowKey(rule, key);
            Long ttl = redisTemplate.getExpire(windowKey, TimeUnit.MILLISECONDS);
            return ttl != null && ttl > 0 ? ttl : 0;
        } catch (Exception e) {
            logger.error("Error getting time until reset for key: {}", key, e);
            return 0;
        }
    }

    @Override
    public void reset(RateLimitRule rule, String key) {
        try {
            String windowKey = getWindowKey(rule, key);
            redisTemplate.delete(windowKey);
            logger.info("Reset fixed window for key: {}", key);
        } catch (Exception e) {
            logger.error("Error resetting window for key: {}", key, e);
        }
    }

    @Override
    public String getAlgorithmInfo(RateLimitRule rule, String key) {
        try {
            long currentCount = getCurrentCount(rule, key);
            long limit = getLimit(rule);
            long timeUntilReset = getTimeUntilReset(rule, key);
            long windowSize = rule.getWindowSizeSeconds();
            
            return String.format("FixedWindow[limit=%d, current=%d, window=%ds, reset_in=%dms]", 
                                limit, currentCount, windowSize, timeUntilReset);
        } catch (Exception e) {
            logger.error("Error getting algorithm info for key: {}", key, e);
            return "FixedWindow[error]";
        }
    }

    private String getWindowKey(RateLimitRule rule, String key) {
        long windowSizeSeconds = rule.getWindowSizeSeconds();
        long currentWindow = Instant.now().getEpochSecond() / windowSizeSeconds;
        return String.format("fixed_window:%d:%s:%d", rule.getId(), key, currentWindow);
    }

    private long getLimit(RateLimitRule rule) {
        long windowSizeSeconds = rule.getWindowSizeSeconds();
        
        // Choose the appropriate limit based on window size
        if (windowSizeSeconds <= 60 && rule.getRequestsPerMinute() > 0) {
            return rule.getRequestsPerMinute();
        } else if (windowSizeSeconds <= 3600 && rule.getRequestsPerHour() > 0) {
            return rule.getRequestsPerHour();
        } else if (windowSizeSeconds <= 86400 && rule.getRequestsPerDay() > 0) {
            return rule.getRequestsPerDay();
        } else if (rule.getRequestsPerSecond() > 0) {
            return rule.getRequestsPerSecond() * windowSizeSeconds;
        }
        
        // Default calculation based on requests per minute
        return Math.max(1, rule.getRequestsPerMinute() * windowSizeSeconds / 60);
    }
}