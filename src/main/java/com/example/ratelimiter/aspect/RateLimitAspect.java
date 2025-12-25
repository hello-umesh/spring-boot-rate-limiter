package com.example.ratelimiter.aspect;

import com.example.ratelimiter.annotation.RateLimit;
import com.example.ratelimiter.enums.RateLimitScope;
import com.example.ratelimiter.service.RateLimitService;
import com.example.ratelimiter.util.ClientInfoUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Map;

@Aspect
@Component
public class RateLimitAspect {
    
    private static final Logger logger = LoggerFactory.getLogger(RateLimitAspect.class);
    
    @Autowired
    private RateLimitService rateLimitService;

    @Around("@annotation(rateLimit)")
    public Object checkRateLimit(ProceedingJoinPoint joinPoint, RateLimit rateLimit) throws Throwable {
        try {
            // Get request context
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes == null) {
                logger.warn("No request context available for rate limiting");
                return joinPoint.proceed();
            }
            
            HttpServletRequest request = attributes.getRequest();
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            
            // Extract client information
            String userId = authentication != null && authentication.isAuthenticated() ? authentication.getName() : null;
            String ipAddress = ClientInfoUtil.getClientIpAddress(request);
            String apiEndpoint = ClientInfoUtil.getRequestPath(request);
            String customKey = rateLimit.key().isEmpty() ? null : rateLimit.key();
            
            // Check rate limit based on scope
            RateLimitService.RateLimitResult result;
            
            if (rateLimit.scope() == RateLimitScope.CUSTOM && !rateLimit.key().isEmpty()) {
                result = rateLimitService.checkRateLimit(rateLimit.scope(), customKey, apiEndpoint);
            } else {
                result = rateLimitService.checkRateLimit(userId, ipAddress, apiEndpoint, customKey);
            }
            
            if (!result.isAllowed()) {
                logger.warn("Rate limit exceeded for {} scope, key: {}, endpoint: {}", 
                           rateLimit.scope(), customKey != null ? customKey : ipAddress, apiEndpoint);
                
                // Return rate limit exceeded response
                Map<String, Object> errorResponse = Map.of(
                    "error", "Rate limit exceeded",
                    "message", rateLimit.message(),
                    "scope", rateLimit.scope(),
                    "currentCount", result.getCurrentCount(),
                    "remainingCapacity", result.getRemainingCapacity(),
                    "timeUntilReset", result.getTimeUntilReset(),
                    "retryAfter", result.getTimeUntilReset() / 1000 // seconds
                );
                
                return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                                   .header("X-RateLimit-Limit", String.valueOf(result.getCurrentCount() + result.getRemainingCapacity()))
                                   .header("X-RateLimit-Remaining", String.valueOf(result.getRemainingCapacity()))
                                   .header("X-RateLimit-Reset", String.valueOf(System.currentTimeMillis() + result.getTimeUntilReset()))
                                   .header("Retry-After", String.valueOf(result.getTimeUntilReset() / 1000))
                                   .body(errorResponse);
            }
            
            // Rate limit passed, proceed with the method execution
            Object response = joinPoint.proceed();
            
            // Add rate limit headers to successful responses
            if (response instanceof ResponseEntity) {
                ResponseEntity<?> responseEntity = (ResponseEntity<?>) response;
                return ResponseEntity.status(responseEntity.getStatusCode())
                                   .headers(responseEntity.getHeaders())
                                   .header("X-RateLimit-Limit", String.valueOf(result.getCurrentCount() + result.getRemainingCapacity()))
                                   .header("X-RateLimit-Remaining", String.valueOf(result.getRemainingCapacity()))
                                   .header("X-RateLimit-Reset", String.valueOf(System.currentTimeMillis() + result.getTimeUntilReset()))
                                   .body(responseEntity.getBody());
            }
            
            return response;
            
        } catch (Exception e) {
            logger.error("Error in rate limit aspect", e);
            // Fail open - allow the request to proceed
            return joinPoint.proceed();
        }
    }
}