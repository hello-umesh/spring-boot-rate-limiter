package com.example.ratelimiter.annotation;

import com.example.ratelimiter.enums.RateLimitAlgorithm;
import com.example.ratelimiter.enums.RateLimitScope;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation to apply rate limiting to methods
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimit {
    
    /**
     * Rate limit scope (USER, IP, API, GLOBAL, CUSTOM)
     */
    RateLimitScope scope() default RateLimitScope.IP;
    
    /**
     * Custom key for CUSTOM scope
     */
    String key() default "";
    
    /**
     * Rate limiting algorithm to use
     */
    RateLimitAlgorithm algorithm() default RateLimitAlgorithm.TOKEN_BUCKET;
    
    /**
     * Maximum requests per second (0 = not set)
     */
    int requestsPerSecond() default 0;
    
    /**
     * Maximum requests per minute (0 = not set)
     */
    int requestsPerMinute() default 10;
    
    /**
     * Maximum requests per hour (0 = not set)
     */
    int requestsPerHour() default 0;
    
    /**
     * Maximum requests per day (0 = not set)
     */
    int requestsPerDay() default 0;
    
    /**
     * Burst capacity for token bucket algorithm
     */
    int burstCapacity() default 0;
    
    /**
     * Priority of this rate limit rule (higher = more priority)
     */
    int priority() default 1;
    
    /**
     * Custom error message when rate limit is exceeded
     */
    String message() default "Rate limit exceeded. Please try again later.";
    
    /**
     * Whether this rate limit is enabled
     */
    boolean enabled() default true;
    
    /**
     * Skip rate limiting for certain conditions
     */
    String skipCondition() default "";
}