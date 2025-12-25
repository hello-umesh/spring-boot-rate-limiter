package com.example.ratelimiter.service;

import com.example.ratelimiter.entity.RateLimitRule;
import com.example.ratelimiter.enums.RateLimitAlgorithm;
import com.example.ratelimiter.enums.RateLimitScope;
import com.example.ratelimiter.repository.RateLimitRuleRepository;
import com.example.ratelimiter.repository.RateLimitViolationRepository;
import com.example.ratelimiter.repository.RateLimitMetricsRepository;
import com.example.ratelimiter.service.algorithm.RateLimitAlgorithmService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationContext;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RateLimitServiceTest {

    @Mock
    private RateLimitRuleRepository ruleRepository;

    @Mock
    private RateLimitViolationRepository violationRepository;

    @Mock
    private RateLimitMetricsRepository metricsRepository;

    @Mock
    private ApplicationContext applicationContext;

    @Mock
    private RateLimitAlgorithmService algorithmService;

    @InjectMocks
    private RateLimitService rateLimitService;

    private RateLimitRule testRule;

    @BeforeEach
    void setUp() {
        // Enable rate limiting
        ReflectionTestUtils.setField(rateLimitService, "rateLimitingEnabled", true);
        ReflectionTestUtils.setField(rateLimitService, "logViolations", true);

        // Create test rule
        testRule = new RateLimitRule();
        testRule.setId(1L);
        testRule.setScope(RateLimitScope.IP);
        testRule.setAlgorithm(RateLimitAlgorithm.TOKEN_BUCKET);
        testRule.setRequestsPerMinute(10);
        testRule.setEnabled(true);
        testRule.setPriority(1);

        // Mock application context
        when(applicationContext.getBean(anyString(), eq(RateLimitAlgorithmService.class)))
                .thenReturn(algorithmService);
    }

    @Test
    void testCheckRateLimit_WhenDisabled_ShouldAllow() {
        // Disable rate limiting
        ReflectionTestUtils.setField(rateLimitService, "rateLimitingEnabled", false);

        RateLimitService.RateLimitResult result = rateLimitService.checkRateLimit(
                "user1", "192.168.1.1", "/api/test", null);

        assertTrue(result.isAllowed());
        verify(ruleRepository, never()).findApplicableRules(anyString(), anyString(), anyString(), anyString());
    }

    @Test
    void testCheckRateLimit_WhenNoRules_ShouldAllow() {
        when(ruleRepository.findApplicableRules(anyString(), anyString(), anyString(), anyString()))
                .thenReturn(Collections.emptyList());

        RateLimitService.RateLimitResult result = rateLimitService.checkRateLimit(
                "user1", "192.168.1.1", "/api/test", null);

        assertTrue(result.isAllowed());
    }

    @Test
    void testCheckRateLimit_WhenAllowed_ShouldReturnTrue() {
        when(ruleRepository.findApplicableRules(anyString(), anyString(), anyString(), anyString()))
                .thenReturn(Arrays.asList(testRule));
        when(algorithmService.isAllowed(eq(testRule), anyString())).thenReturn(true);

        RateLimitService.RateLimitResult result = rateLimitService.checkRateLimit(
                "user1", "192.168.1.1", "/api/test", null);

        assertTrue(result.isAllowed());
        verify(algorithmService).isAllowed(eq(testRule), anyString());
    }

    @Test
    void testCheckRateLimit_WhenBlocked_ShouldReturnFalse() {
        when(ruleRepository.findApplicableRules(anyString(), anyString(), anyString(), anyString()))
                .thenReturn(Arrays.asList(testRule));
        when(algorithmService.isAllowed(eq(testRule), anyString())).thenReturn(false);
        when(algorithmService.getCurrentCount(eq(testRule), anyString())).thenReturn(10L);
        when(algorithmService.getRemainingCapacity(eq(testRule), anyString())).thenReturn(0L);
        when(algorithmService.getTimeUntilReset(eq(testRule), anyString())).thenReturn(60000L);
        when(algorithmService.getAlgorithmInfo(eq(testRule), anyString())).thenReturn("TokenBucket[info]");

        RateLimitService.RateLimitResult result = rateLimitService.checkRateLimit(
                "user1", "192.168.1.1", "/api/test", null);

        assertFalse(result.isAllowed());
        assertEquals(testRule, result.getRule());
        assertEquals(10L, result.getCurrentCount());
        assertEquals(0L, result.getRemainingCapacity());
        assertEquals(60000L, result.getTimeUntilReset());
        
        verify(violationRepository).save(any());
        verify(metricsRepository).save(any());
    }

    @Test
    void testCheckRateLimit_WithScope_ShouldWork() {
        when(ruleRepository.findByScopeAndScopeKeyAndEnabledTrueOrderByPriorityDesc(
                eq(RateLimitScope.USER), anyString())).thenReturn(Arrays.asList(testRule));
        when(algorithmService.isAllowed(eq(testRule), anyString())).thenReturn(true);

        RateLimitService.RateLimitResult result = rateLimitService.checkRateLimit(
                RateLimitScope.USER, "user1", "/api/test");

        assertTrue(result.isAllowed());
    }

    @Test
    void testResetRateLimit_ShouldCallAlgorithmService() {
        when(ruleRepository.findById(1L)).thenReturn(java.util.Optional.of(testRule));

        rateLimitService.resetRateLimit(1L, "test-key");

        verify(algorithmService).reset(eq(testRule), eq("test-key"));
    }

    @Test
    void testGetRateLimitStatus_ShouldReturnStatus() {
        when(algorithmService.getCurrentCount(eq(testRule), anyString())).thenReturn(5L);
        when(algorithmService.getRemainingCapacity(eq(testRule), anyString())).thenReturn(5L);
        when(algorithmService.getTimeUntilReset(eq(testRule), anyString())).thenReturn(30000L);
        when(algorithmService.getAlgorithmInfo(eq(testRule), anyString())).thenReturn("TokenBucket[info]");

        RateLimitService.RateLimitStatus status = rateLimitService.getRateLimitStatus(testRule, "test-key");

        assertNotNull(status);
        assertEquals(testRule, status.getRule());
        assertEquals("test-key", status.getKey());
        assertEquals(5L, status.getCurrentCount());
        assertEquals(5L, status.getRemainingCapacity());
        assertEquals(30000L, status.getTimeUntilReset());
        assertEquals("TokenBucket[info]", status.getAlgorithmInfo());
    }

    @Test
    void testCheckRateLimit_WithException_ShouldFailOpen() {
        when(ruleRepository.findApplicableRules(anyString(), anyString(), anyString(), anyString()))
                .thenThrow(new RuntimeException("Database error"));

        RateLimitService.RateLimitResult result = rateLimitService.checkRateLimit(
                "user1", "192.168.1.1", "/api/test", null);

        assertTrue(result.isAllowed()); // Should fail open
    }
}