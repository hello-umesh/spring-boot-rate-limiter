package com.example.ratelimiter.service.algorithm;

import com.example.ratelimiter.entity.RateLimitRule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service("slidingWindowCounterAlgorithm")
public class SlidingWindowCounterAlgorithm implements RateLimitAlgorithmService {
    
    private static final Logger logger = LoggerFactory.getLogger(SlidingWindowCounterAlgorithm.class);
    
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    
    private final ConcurrentHashMap<String, SlidingWindowState> windowStates = new ConcurrentHashMap<>();

    @Override
    public boolean isAllowed(RateLimitRule rule, String key) {
        try {
            String windowKey = getWindowKey(rule, key);
            long now = Instant.now().toEpochMilli();
            long windowSizeMs = getWindowSizeMs(rule);
            int subWindowCount = getSubWindowCount(rule);
            long subWindowSizeMs = windowSizeMs / subWindowCount;
            int maxRequests = getMaxRequests(rule);
            
            SlidingWindowState state = windowStates.computeIfAbsent(windowKey, k -> new SlidingWindowState(subWindowCount));
            
            synchronized (state) {
                // Clean old sub-windows
                cleanOldSubWindows(state, now, subWindowSizeMs);
                
                // Calculate current request count
                long currentCount = getCurrentRequestCount(state);
                
                if (currentCount >= maxRequests) {
                    logger.debug("Sliding window counter check for key {}: blocked, count={}, limit={}", 
                                key, currentCount, maxRequests);
                    return false;
                }
                
                // Add request to current sub-window
                long currentSubWindow = now / subWindowSizeMs;
                state.subWindows.computeIfAbsent(currentSubWindow, k -> new AtomicLong(0)).incrementAndGet();
                
                logger.debug("Sliding window counter check for key {}: allowed, count={}, limit={}", 
                            key, currentCount + 1, maxRequests);
                
                return true;
            }
        } catch (Exception e) {
            logger.error("Error in sliding window counter algorithm for key: {}", key, e);
            return true; // Fail open
        }
    }

    @Override
    public long getCurrentCount(RateLimitRule rule, String key) {
        try {
            String windowKey = getWindowKey(rule, key);
            SlidingWindowState state = windowStates.get(windowKey);
            
            if (state == null) {
                return 0;
            }
            
            synchronized (state) {
                long now = Instant.now().toEpochMilli();
                long windowSizeMs = getWindowSizeMs(rule);
                int subWindowCount = getSubWindowCount(rule);
                long subWindowSizeMs = windowSizeMs / subWindowCount;
                
                // Clean old sub-windows
                cleanOldSubWindows(state, now, subWindowSizeMs);
                
                return getCurrentRequestCount(state);
            }
        } catch (Exception e) {
            logger.error("Error getting current count for key: {}", key, e);
            return 0;
        }
    }

    @Override
    public long getRemainingCapacity(RateLimitRule rule, String key) {
        try {
            int maxRequests = getMaxRequests(rule);
            long currentCount = getCurrentCount(rule, key);
            return Math.max(0, maxRequests - currentCount);
        } catch (Exception e) {
            logger.error("Error getting remaining capacity for key: {}", key, e);
            return 0;
        }
    }

    @Override
    public long getTimeUntilReset(RateLimitRule rule, String key) {
        try {
            String windowKey = getWindowKey(rule, key);
            SlidingWindowState state = windowStates.get(windowKey);
            
            if (state == null || state.subWindows.isEmpty()) {
                return 0;
            }
            
            synchronized (state) {
                long now = Instant.now().toEpochMilli();
                long windowSizeMs = getWindowSizeMs(rule);
                int subWindowCount = getSubWindowCount(rule);
                long subWindowSizeMs = windowSizeMs / subWindowCount;
                
                // Find the oldest sub-window
                long oldestSubWindow = state.subWindows.keySet().stream()
                        .mapToLong(Long::longValue)
                        .min()
                        .orElse(now / subWindowSizeMs);
                
                long oldestSubWindowEndTime = (oldestSubWindow + 1) * subWindowSizeMs;
                return Math.max(0, oldestSubWindowEndTime - now);
            }
        } catch (Exception e) {
            logger.error("Error getting time until reset for key: {}", key, e);
            return 0;
        }
    }

    @Override
    public void reset(RateLimitRule rule, String key) {
        try {
            String windowKey = getWindowKey(rule, key);
            windowStates.remove(windowKey);
            
            // Also clear from Redis if using distributed windows
            redisTemplate.delete("sliding_window_counter:" + windowKey);
            
            logger.info("Reset sliding window counter for key: {}", key);
        } catch (Exception e) {
            logger.error("Error resetting sliding window counter for key: {}", key, e);
        }
    }

    @Override
    public String getAlgorithmInfo(RateLimitRule rule, String key) {
        try {
            int maxRequests = getMaxRequests(rule);
            long currentCount = getCurrentCount(rule, key);
            long windowSizeMs = getWindowSizeMs(rule);
            int subWindowCount = getSubWindowCount(rule);
            
            return String.format("SlidingWindowCounter[limit=%d, current=%d, windowSize=%dms, subWindows=%d]", 
                                maxRequests, currentCount, windowSizeMs, subWindowCount);
        } catch (Exception e) {
            logger.error("Error getting algorithm info for key: {}", key, e);
            return "SlidingWindowCounter[error]";
        }
    }

    private void cleanOldSubWindows(SlidingWindowState state, long now, long subWindowSizeMs) {
        long currentSubWindow = now / subWindowSizeMs;
        long windowSizeInSubWindows = state.maxSubWindows;
        long oldestValidSubWindow = currentSubWindow - windowSizeInSubWindows + 1;
        
        state.subWindows.entrySet().removeIf(entry -> entry.getKey() < oldestValidSubWindow);
    }

    private long getCurrentRequestCount(SlidingWindowState state) {
        return state.subWindows.values().stream()
                .mapToLong(AtomicLong::get)
                .sum();
    }

    private String getWindowKey(RateLimitRule rule, String key) {
        return String.format("sliding_window_counter:%d:%s", rule.getId(), key);
    }

    private long getWindowSizeMs(RateLimitRule rule) {
        if (rule.getRequestsPerSecond() > 0) {
            return 1000; // 1 second
        } else if (rule.getRequestsPerMinute() > 0) {
            return 60000; // 1 minute
        } else if (rule.getRequestsPerHour() > 0) {
            return 3600000; // 1 hour
        }
        
        return 60000; // Default: 1 minute
    }

    private int getSubWindowCount(RateLimitRule rule) {
        // Default to 6 sub-windows for better accuracy
        return 6;
    }

    private int getMaxRequests(RateLimitRule rule) {
        if (rule.getRequestsPerSecond() > 0) {
            return rule.getRequestsPerSecond();
        } else if (rule.getRequestsPerMinute() > 0) {
            return rule.getRequestsPerMinute();
        } else if (rule.getRequestsPerHour() > 0) {
            return rule.getRequestsPerHour();
        }
        
        return 100; // Default
    }

    public void clearWindow(String key) {
        windowStates.remove(key);
    }

    public void clearAllWindows() {
        windowStates.clear();
    }

    public int getWindowCount() {
        return windowStates.size();
    }

    private static class SlidingWindowState {
        final ConcurrentHashMap<Long, AtomicLong> subWindows = new ConcurrentHashMap<>();
        final int maxSubWindows;

        SlidingWindowState(int maxSubWindows) {
            this.maxSubWindows = maxSubWindows;
        }
    }
}