package com.example.ratelimiter.service.algorithm;

import com.example.ratelimiter.entity.RateLimitRule;
import com.example.ratelimiter.enums.RateLimitAlgorithm;
import com.example.ratelimiter.enums.RateLimitScope;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class TokenBucketAlgorithmTest {

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @InjectMocks
    private TokenBucketAlgorithm tokenBucketAlgorithm;

    private RateLimitRule testRule;

    @BeforeEach
    void setUp() {
        testRule = new RateLimitRule();
        testRule.setId(1L);
        testRule.setScope(RateLimitScope.IP);
        testRule.setAlgorithm(RateLimitAlgorithm.TOKEN_BUCKET);
        testRule.setRequestsPerSecond(10);
        testRule.setBurstCapacity(20);
        testRule.setEnabled(true);
    }

    @Test
    void testIsAllowed_InitialRequests_ShouldAllow() {
        String key = "test-key";
        
        // First few requests should be allowed due to burst capacity
        for (int i = 0; i < 15; i++) {
            assertTrue(tokenBucketAlgorithm.isAllowed(testRule, key), 
                      "Request " + (i + 1) + " should be allowed");
        }
    }

    @Test
    void testIsAllowed_ExceedingCapacity_ShouldBlock() {
        String key = "test-key";
        
        // Consume all tokens
        for (int i = 0; i < 20; i++) {
            tokenBucketAlgorithm.isAllowed(testRule, key);
        }
        
        // Next request should be blocked
        assertFalse(tokenBucketAlgorithm.isAllowed(testRule, key));
    }

    @Test
    void testGetCurrentCount_ShouldReturnCorrectCount() {
        String key = "test-key";
        
        // Consume some tokens
        for (int i = 0; i < 5; i++) {
            tokenBucketAlgorithm.isAllowed(testRule, key);
        }
        
        long currentCount = tokenBucketAlgorithm.getCurrentCount(testRule, key);
        assertEquals(5L, currentCount);
    }

    @Test
    void testGetRemainingCapacity_ShouldReturnCorrectCapacity() {
        String key = "test-key";
        
        // Consume some tokens
        for (int i = 0; i < 5; i++) {
            tokenBucketAlgorithm.isAllowed(testRule, key);
        }
        
        long remainingCapacity = tokenBucketAlgorithm.getRemainingCapacity(testRule, key);
        assertEquals(15L, remainingCapacity); // 20 - 5 = 15
    }

    @Test
    void testReset_ShouldClearBucket() {
        String key = "test-key";
        
        // Consume all tokens
        for (int i = 0; i < 20; i++) {
            tokenBucketAlgorithm.isAllowed(testRule, key);
        }
        
        // Should be blocked
        assertFalse(tokenBucketAlgorithm.isAllowed(testRule, key));
        
        // Reset bucket
        tokenBucketAlgorithm.reset(testRule, key);
        
        // Should be allowed again
        assertTrue(tokenBucketAlgorithm.isAllowed(testRule, key));
    }

    @Test
    void testGetAlgorithmInfo_ShouldReturnInfo() {
        String key = "test-key";
        
        String info = tokenBucketAlgorithm.getAlgorithmInfo(testRule, key);
        
        assertNotNull(info);
        assertTrue(info.contains("TokenBucket"));
        assertTrue(info.contains("capacity=20"));
        assertTrue(info.contains("refillRate=10"));
    }

    @Test
    void testDifferentKeys_ShouldBeIndependent() {
        String key1 = "key1";
        String key2 = "key2";
        
        // Consume all tokens for key1
        for (int i = 0; i < 20; i++) {
            tokenBucketAlgorithm.isAllowed(testRule, key1);
        }
        
        // key1 should be blocked
        assertFalse(tokenBucketAlgorithm.isAllowed(testRule, key1));
        
        // key2 should still be allowed
        assertTrue(tokenBucketAlgorithm.isAllowed(testRule, key2));
    }

    @Test
    void testRuleWithRequestsPerMinute_ShouldWork() {
        RateLimitRule minuteRule = new RateLimitRule();
        minuteRule.setId(2L);
        minuteRule.setScope(RateLimitScope.USER);
        minuteRule.setAlgorithm(RateLimitAlgorithm.TOKEN_BUCKET);
        minuteRule.setRequestsPerMinute(60);
        minuteRule.setEnabled(true);
        
        String key = "minute-key";
        
        assertTrue(tokenBucketAlgorithm.isAllowed(minuteRule, key));
        
        String info = tokenBucketAlgorithm.getAlgorithmInfo(minuteRule, key);
        assertTrue(info.contains("TokenBucket"));
    }

    @Test
    void testClearAllBuckets_ShouldClearAll() {
        String key1 = "key1";
        String key2 = "key2";
        
        // Create buckets
        tokenBucketAlgorithm.isAllowed(testRule, key1);
        tokenBucketAlgorithm.isAllowed(testRule, key2);
        
        assertEquals(2, tokenBucketAlgorithm.getBucketCount());
        
        tokenBucketAlgorithm.clearAllBuckets();
        
        assertEquals(0, tokenBucketAlgorithm.getBucketCount());
    }
}