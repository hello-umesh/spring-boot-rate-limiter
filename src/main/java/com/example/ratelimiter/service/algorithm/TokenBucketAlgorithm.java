package com.example.ratelimiter.service.algorithm;

import com.example.ratelimiter.entity.RateLimitRule;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Bucket4j;
import io.github.bucket4j.Refill;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;

@Service("tokenBucketAlgorithm")
public class TokenBucketAlgorithm implements RateLimitAlgorithmService {
    
    private static final Logger logger = LoggerFactory.getLogger(TokenBucketAlgorithm.class);
    
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    
    private final ConcurrentHashMap<String, Bucket> localBuckets = new ConcurrentHashMap<>();

    @Override
    public boolean isAllowed(RateLimitRule rule, String key) {
        try {
            Bucket bucket = getBucket(rule, key);
            boolean allowed = bucket.tryConsume(1);
            
            logger.debug("Token bucket check for key {}: allowed={}, available={}", 
                        key, allowed, bucket.getAvailableTokens());
            
            return allowed;
        } catch (Exception e) {
            logger.error("Error in token bucket algorithm for key: {}", key, e);
            return true; // Fail open
        }
    }

    @Override
    public long getCurrentCount(RateLimitRule rule, String key) {
        try {
            Bucket bucket = getBucket(rule, key);
            long capacity = getCapacity(rule);
            return capacity - bucket.getAvailableTokens();
        } catch (Exception e) {
            logger.error("Error getting current count for key: {}", key, e);
            return 0;
        }
    }

    @Override
    public long getRemainingCapacity(RateLimitRule rule, String key) {
        try {
            Bucket bucket = getBucket(rule, key);
            return bucket.getAvailableTokens();
        } catch (Exception e) {
            logger.error("Error getting remaining capacity for key: {}", key, e);
            return 0;
        }
    }

    @Override
    public long getTimeUntilReset(RateLimitRule rule, String key) {
        try {
            Bucket bucket = getBucket(rule, key);
            return bucket.estimateAbilityToConsume(1).getNanosToWaitForRefill() / 1_000_000; // Convert to milliseconds
        } catch (Exception e) {
            logger.error("Error getting time until reset for key: {}", key, e);
            return 0;
        }
    }

    @Override
    public void reset(RateLimitRule rule, String key) {
        try {
            String bucketKey = getBucketKey(rule, key);
            localBuckets.remove(bucketKey);
            
            // Also clear from Redis if using distributed buckets
            redisTemplate.delete("bucket:" + bucketKey);
            
            logger.info("Reset token bucket for key: {}", key);
        } catch (Exception e) {
            logger.error("Error resetting bucket for key: {}", key, e);
        }
    }

    @Override
    public String getAlgorithmInfo(RateLimitRule rule, String key) {
        try {
            Bucket bucket = getBucket(rule, key);
            long available = bucket.getAvailableTokens();
            long capacity = getCapacity(rule);
            long refillRate = getRefillRate(rule);
            
            return String.format("TokenBucket[capacity=%d, available=%d, refillRate=%d/sec]", 
                                capacity, available, refillRate);
        } catch (Exception e) {
            logger.error("Error getting algorithm info for key: {}", key, e);
            return "TokenBucket[error]";
        }
    }

    private Bucket getBucket(RateLimitRule rule, String key) {
        String bucketKey = getBucketKey(rule, key);
        
        return localBuckets.computeIfAbsent(bucketKey, k -> {
            long capacity = getCapacity(rule);
            long refillRate = getRefillRate(rule);
            Duration refillPeriod = getRefillPeriod(rule);
            
            Bandwidth limit = Bandwidth.classic(capacity, Refill.intervally(refillRate, refillPeriod));
            
            return Bucket4j.builder()
                    .addLimit(limit)
                    .build();
        });
    }

    private String getBucketKey(RateLimitRule rule, String key) {
        return String.format("token_bucket:%d:%s", rule.getId(), key);
    }

    private long getCapacity(RateLimitRule rule) {
        if (rule.getBurstCapacity() > 0) {
            return rule.getBurstCapacity();
        }
        
        // Use the highest configured limit as capacity
        if (rule.getRequestsPerSecond() > 0) {
            return rule.getRequestsPerSecond() * 2; // Allow 2x burst
        } else if (rule.getRequestsPerMinute() > 0) {
            return rule.getRequestsPerMinute();
        } else if (rule.getRequestsPerHour() > 0) {
            return Math.max(rule.getRequestsPerHour() / 60, 1); // At least 1
        }
        
        return 100; // Default capacity
    }

    private long getRefillRate(RateLimitRule rule) {
        if (rule.getRequestsPerSecond() > 0) {
            return rule.getRequestsPerSecond();
        } else if (rule.getRequestsPerMinute() > 0) {
            return rule.getRequestsPerMinute();
        } else if (rule.getRequestsPerHour() > 0) {
            return rule.getRequestsPerHour();
        }
        
        return 10; // Default refill rate
    }

    private Duration getRefillPeriod(RateLimitRule rule) {
        if (rule.getRequestsPerSecond() > 0) {
            return Duration.ofSeconds(1);
        } else if (rule.getRequestsPerMinute() > 0) {
            return Duration.ofMinutes(1);
        } else if (rule.getRequestsPerHour() > 0) {
            return Duration.ofHours(1);
        }
        
        return Duration.ofMinutes(1); // Default period
    }

    public void clearBucket(String key) {
        localBuckets.remove(key);
    }

    public void clearAllBuckets() {
        localBuckets.clear();
    }

    public int getBucketCount() {
        return localBuckets.size();
    }
}