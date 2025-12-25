package com.example.ratelimiter.service.algorithm;

import com.example.ratelimiter.entity.RateLimitRule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Service("slidingWindowLogAlgorithm")
public class SlidingWindowLogAlgorithm implements RateLimitAlgorithmService {
    
    private static final Logger logger = LoggerFactory.getLogger(SlidingWindowLogAlgorithm.class);
    
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Override
    public boolean isAllowed(RateLimitRule rule, String key) {
        try {
            String logKey = getLogKey(rule, key);
            long limit = getLimit(rule);
            long windowSizeSeconds = rule.getWindowSizeSeconds();
            long currentTime = Instant.now().getEpochSecond();
            long windowStart = currentTime - windowSizeSeconds;
            
            // Remove expired entries
            redisTemplate.opsForZSet().removeRangeByScore(logKey, 0, windowStart);
            
            // Get current count
            Long currentCount = redisTemplate.opsForZSet().zCard(logKey);
            if (currentCount == null) {
                currentCount = 0L;
            }
            
            if (currentCount >= limit) {
                logger.debug("Sliding window log limit exceeded for key {}: count={}, limit={}", 
                           key, currentCount, limit);
                return false;
            }
            
            // Add current request timestamp
            redisTemplate.opsForZSet().add(logKey, currentTime + ":" + System.nanoTime(), currentTime);
            
            // Set expiration for the key
            redisTemplate.expire(logKey, windowSizeSeconds + 60, TimeUnit.SECONDS); // Extra buffer
            
            logger.debug("Sliding window log check for key {}: count={}, limit={}, allowed=true", 
                        key, currentCount + 1, limit);
            
            return true;
            
        } catch (Exception e) {
            logger.error("Error in sliding window log algorithm for key: {}", key, e);
            return true; // Fail open
        }
    }

    @Override
    public long getCurrentCount(RateLimitRule rule, String key) {
        try {
            String logKey = getLogKey(rule, key);
            long windowSizeSeconds = rule.getWindowSizeSeconds();
            long currentTime = Instant.now().getEpochSecond();
            long windowStart = currentTime - windowSizeSeconds;
            
            // Remove expired entries first
            redisTemplate.opsForZSet().removeRangeByScore(logKey, 0, windowStart);
            
            Long count = redisTemplate.opsForZSet().zCard(logKey);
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
            String logKey = getLogKey(rule, key);
            long windowSizeSeconds = rule.getWindowSizeSeconds();
            
            // Get the oldest entry in the current window
            Set<Object> oldestEntries = redisTemplate.opsForZSet().range(logKey, 0, 0);
            if (oldestEntries.isEmpty()) {
                return 0;
            }
            
            // Extract timestamp from the oldest entry
            String oldestEntry = oldestEntries.iterator().next().toString();
            long oldestTimestamp = Long.parseLong(oldestEntry.split(":")[0]);
            long currentTime = Instant.now().getEpochSecond();
            
            // Time until the oldest entry expires
            long timeUntilExpiry = (oldestTimestamp + windowSizeSeconds) - currentTime;
            return Math.max(0, timeUntilExpiry * 1000); // Convert to milliseconds
            
        } catch (Exception e) {
            logger.error("Error getting time until reset for key: {}", key, e);
            return 0;
        }
    }

    @Override
    public void reset(RateLimitRule rule, String key) {
        try {
            String logKey = getLogKey(rule, key);
            redisTemplate.delete(logKey);
            logger.info("Reset sliding window log for key: {}", key);
        } catch (Exception e) {
            logger.error("Error resetting sliding window log for key: {}", key, e);
        }
    }

    @Override
    public String getAlgorithmInfo(RateLimitRule rule, String key) {
        try {
            long currentCount = getCurrentCount(rule, key);
            long limit = getLimit(rule);
            long timeUntilReset = getTimeUntilReset(rule, key);
            long windowSize = rule.getWindowSizeSeconds();
            
            return String.format("SlidingWindowLog[limit=%d, current=%d, window=%ds, oldest_expires_in=%dms]", 
                                limit, currentCount, windowSize, timeUntilReset);
        } catch (Exception e) {
            logger.error("Error getting algorithm info for key: {}", key, e);
            return "SlidingWindowLog[error]";
        }
    }

    private String getLogKey(RateLimitRule rule, String key) {
        return String.format("sliding_log:%d:%s", rule.getId(), key);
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

    /**
     * Clean up expired entries for all keys (maintenance operation)
     */
    public void cleanupExpiredEntries() {
        try {
            // This would typically be called by a scheduled task
            // Implementation would scan for sliding_log:* keys and clean them up
            logger.info("Cleaning up expired sliding window log entries");
        } catch (Exception e) {
            logger.error("Error cleaning up expired entries", e);
        }
    }
}