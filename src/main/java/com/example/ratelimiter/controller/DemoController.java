package com.example.ratelimiter.controller;

import com.example.ratelimiter.annotation.RateLimit;
import com.example.ratelimiter.enums.RateLimitAlgorithm;
import com.example.ratelimiter.enums.RateLimitScope;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/demo")
public class DemoController {

    /**
     * Public endpoint with IP-based rate limiting
     */
    @GetMapping("/public")
    @RateLimit(
        scope = RateLimitScope.IP,
        algorithm = RateLimitAlgorithm.TOKEN_BUCKET,
        requestsPerMinute = 10,
        burstCapacity = 5,
        message = "Too many requests from your IP. Please wait before trying again."
    )
    public ResponseEntity<Map<String, Object>> publicEndpoint() {
        return ResponseEntity.ok(Map.of(
            "message", "This is a public endpoint with IP-based rate limiting",
            "timestamp", LocalDateTime.now(),
            "rateLimit", "10 requests per minute, burst capacity: 5"
        ));
    }

    /**
     * User endpoint with user-based rate limiting
     */
    @GetMapping("/user")
    @RateLimit(
        scope = RateLimitScope.USER,
        algorithm = RateLimitAlgorithm.LEAKY_BUCKET,
        requestsPerMinute = 20,
        message = "User rate limit exceeded. Please slow down your requests."
    )
    public ResponseEntity<Map<String, Object>> userEndpoint() {
        return ResponseEntity.ok(Map.of(
            "message", "This is a user endpoint with user-based rate limiting",
            "timestamp", LocalDateTime.now(),
            "rateLimit", "20 requests per minute per user"
        ));
    }

    /**
     * Search endpoint with strict rate limiting
     */
    @GetMapping("/search")
    @RateLimit(
        scope = RateLimitScope.IP,
        algorithm = RateLimitAlgorithm.FIXED_WINDOW,
        requestsPerSecond = 2,
        message = "Search rate limit exceeded. Maximum 2 searches per second."
    )
    public ResponseEntity<Map<String, Object>> searchEndpoint(@RequestParam String query) {
        return ResponseEntity.ok(Map.of(
            "message", "Search results for: " + query,
            "timestamp", LocalDateTime.now(),
            "rateLimit", "2 requests per second"
        ));
    }

    /**
     * Upload endpoint with hourly limits
     */
    @PostMapping("/upload")
    @RateLimit(
        scope = RateLimitScope.USER,
        algorithm = RateLimitAlgorithm.SLIDING_WINDOW_LOG,
        requestsPerHour = 100,
        message = "Upload rate limit exceeded. Maximum 100 uploads per hour."
    )
    public ResponseEntity<Map<String, Object>> uploadEndpoint(@RequestBody Map<String, Object> data) {
        return ResponseEntity.ok(Map.of(
            "message", "File uploaded successfully",
            "timestamp", LocalDateTime.now(),
            "rateLimit", "100 uploads per hour per user",
            "uploadedData", data
        ));
    }

    /**
     * API endpoint with custom key rate limiting
     */
    @GetMapping("/api/{apiKey}")
    @RateLimit(
        scope = RateLimitScope.CUSTOM,
        key = "api_key",
        algorithm = RateLimitAlgorithm.SLIDING_WINDOW_COUNTER,
        requestsPerMinute = 50,
        message = "API key rate limit exceeded. Maximum 50 requests per minute per API key."
    )
    public ResponseEntity<Map<String, Object>> apiEndpoint(@PathVariable String apiKey) {
        return ResponseEntity.ok(Map.of(
            "message", "API response for key: " + apiKey,
            "timestamp", LocalDateTime.now(),
            "rateLimit", "50 requests per minute per API key"
        ));
    }

    /**
     * Heavy operation with very strict limits
     */
    @PostMapping("/heavy-operation")
    @RateLimit(
        scope = RateLimitScope.USER,
        algorithm = RateLimitAlgorithm.TOKEN_BUCKET,
        requestsPerHour = 5,
        burstCapacity = 2,
        message = "Heavy operation rate limit exceeded. Maximum 5 operations per hour."
    )
    public ResponseEntity<Map<String, Object>> heavyOperation(@RequestBody Map<String, Object> data) {
        // Simulate heavy processing
        try {
            Thread.sleep(1000); // 1 second delay
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        return ResponseEntity.ok(Map.of(
            "message", "Heavy operation completed",
            "timestamp", LocalDateTime.now(),
            "rateLimit", "5 operations per hour per user",
            "processingTime", "1 second",
            "result", data
        ));
    }

    /**
     * Global endpoint (no rate limiting for testing)
     */
    @GetMapping("/unlimited")
    public ResponseEntity<Map<String, Object>> unlimitedEndpoint() {
        return ResponseEntity.ok(Map.of(
            "message", "This endpoint has no rate limiting",
            "timestamp", LocalDateTime.now(),
            "rateLimit", "None"
        ));
    }

    /**
     * Status endpoint to check current rate limit status
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> statusEndpoint() {
        return ResponseEntity.ok(Map.of(
            "message", "Rate limiter service is running",
            "timestamp", LocalDateTime.now(),
            "version", "1.0.0",
            "algorithms", new String[]{
                "TOKEN_BUCKET", "LEAKY_BUCKET", "FIXED_WINDOW", 
                "SLIDING_WINDOW_LOG", "SLIDING_WINDOW_COUNTER"
            }
        ));
    }
}