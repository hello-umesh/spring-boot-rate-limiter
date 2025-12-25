package com.example.ratelimiter.controller;

import com.example.ratelimiter.service.RateLimitService;
import com.example.ratelimiter.util.ClientInfoUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/rate-limit")
@CrossOrigin(origins = {"http://localhost:3000", "http://localhost:3001"})
public class RateLimitController {
    
    private static final Logger logger = LoggerFactory.getLogger(RateLimitController.class);
    
    @Autowired
    private RateLimitService rateLimitService;

    @PostMapping("/check")
    public ResponseEntity<?> checkRateLimit(@RequestBody(required = false) Map<String, String> request,
                                           HttpServletRequest httpRequest,
                                           Authentication authentication) {
        
        String userId = authentication != null ? authentication.getName() : null;
        String ipAddress = ClientInfoUtil.getClientIpAddress(httpRequest);
        String apiEndpoint = request != null ? request.get("apiEndpoint") : null;
        String customKey = request != null ? request.get("customKey") : null;
        
        logger.debug("Checking rate limit for user: {}, IP: {}, endpoint: {}", userId, ipAddress, apiEndpoint);
        
        try {
            RateLimitService.RateLimitResult result = rateLimitService.checkRateLimit(userId, ipAddress, apiEndpoint, customKey);
            
            if (result.isAllowed()) {
                return ResponseEntity.ok(Map.of(
                    "allowed", true,
                    "message", "Request allowed"
                ));
            } else {
                return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(Map.of(
                    "allowed", false,
                    "message", "Rate limit exceeded",
                    "rule", Map.of(
                        "id", result.getRule().getId(),
                        "name", result.getRule().getName(),
                        "scope", result.getRule().getScope(),
                        "algorithm", result.getRule().getAlgorithm()
                    ),
                    "currentCount", result.getCurrentCount(),
                    "remainingCapacity", result.getRemainingCapacity(),
                    "timeUntilReset", result.getTimeUntilReset(),
                    "algorithmInfo", result.getAlgorithmInfo()
                ));
            }
            
        } catch (Exception e) {
            logger.error("Error checking rate limit", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "error", "Internal server error",
                "message", e.getMessage()
            ));
        }
    }

    @PostMapping("/reset/{ruleId}")
    public ResponseEntity<?> resetRateLimit(@PathVariable Long ruleId,
                                           @RequestParam String key,
                                           Authentication authentication) {
        
        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                "error", "Authentication required"
            ));
        }
        
        try {
            rateLimitService.resetRateLimit(ruleId, key);
            
            return ResponseEntity.ok(Map.of(
                "message", "Rate limit reset successfully",
                "ruleId", ruleId,
                "key", key
            ));
            
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                "error", "Invalid request",
                "message", e.getMessage()
            ));
        } catch (Exception e) {
            logger.error("Error resetting rate limit", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "error", "Internal server error",
                "message", e.getMessage()
            ));
        }
    }

    @GetMapping("/status/{ruleId}")
    public ResponseEntity<?> getRateLimitStatus(@PathVariable Long ruleId,
                                               @RequestParam String key,
                                               Authentication authentication) {
        
        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                "error", "Authentication required"
            ));
        }
        
        try {
            // This would require getting the rule first
            // Implementation would fetch the rule and get status
            return ResponseEntity.ok(Map.of(
                "message", "Status endpoint - implementation needed",
                "ruleId", ruleId,
                "key", key
            ));
            
        } catch (Exception e) {
            logger.error("Error getting rate limit status", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "error", "Internal server error",
                "message", e.getMessage()
            ));
        }
    }
}