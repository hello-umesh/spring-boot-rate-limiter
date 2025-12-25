package com.example.ratelimiter.service.algorithm;

import com.example.ratelimiter.entity.RateLimitRule;

public interface RateLimitAlgorithmService {
    
    /**
     * Check if a request is allowed based on the rate limit rule
     * @param rule The rate limit rule to apply
     * @param key The unique key for the client/scope
     * @return true if request is allowed, false otherwise
     */
    boolean isAllowed(RateLimitRule rule, String key);
    
    /**
     * Get the current count for the given key
     * @param rule The rate limit rule
     * @param key The unique key for the client/scope
     * @return Current request count
     */
    long getCurrentCount(RateLimitRule rule, String key);
    
    /**
     * Get the remaining capacity for the given key
     * @param rule The rate limit rule
     * @param key The unique key for the client/scope
     * @return Remaining capacity
     */
    long getRemainingCapacity(RateLimitRule rule, String key);
    
    /**
     * Get the time until the next reset/refill
     * @param rule The rate limit rule
     * @param key The unique key for the client/scope
     * @return Time in milliseconds until reset
     */
    long getTimeUntilReset(RateLimitRule rule, String key);
    
    /**
     * Reset the rate limit for the given key
     * @param rule The rate limit rule
     * @param key The unique key for the client/scope
     */
    void reset(RateLimitRule rule, String key);
    
    /**
     * Get algorithm-specific information
     * @param rule The rate limit rule
     * @param key The unique key for the client/scope
     * @return Algorithm-specific information as a string
     */
    String getAlgorithmInfo(RateLimitRule rule, String key);
}