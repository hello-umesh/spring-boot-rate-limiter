package com.example.ratelimiter.controller;

import com.example.ratelimiter.entity.RateLimitMetrics;
import com.example.ratelimiter.entity.RateLimitViolation;
import com.example.ratelimiter.repository.RateLimitMetricsRepository;
import com.example.ratelimiter.repository.RateLimitViolationRepository;
import com.example.ratelimiter.service.RateLimitService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/rate-limit/metrics")
public class MetricsController {
    
    @Autowired
    private RateLimitMetricsRepository metricsRepository;
    
    @Autowired
    private RateLimitViolationRepository violationRepository;
    
    @Autowired
    private RateLimitService rateLimitService;

    /**
     * Get rate limit metrics for a specific rule
     */
    @GetMapping("/rule/{ruleId}")
    public ResponseEntity<Page<RateLimitMetrics>> getMetricsByRule(
            @PathVariable Long ruleId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime since,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime until) {
        
        Pageable pageable = PageRequest.of(page, size, Sort.by("timestamp").descending());
        Page<RateLimitMetrics> metrics;
        
        if (since != null && until != null) {
            metrics = metricsRepository.findByRuleIdAndTimestampBetween(ruleId, since, until, pageable);
        } else if (since != null) {
            metrics = metricsRepository.findByRuleIdAndTimestampAfter(ruleId, since, pageable);
        } else {
            metrics = metricsRepository.findByRuleId(ruleId, pageable);
        }
        
        return ResponseEntity.ok(metrics);
    }

    /**
     * Get rate limit metrics for a specific client
     */
    @GetMapping("/client/{clientId}")
    public ResponseEntity<Page<RateLimitMetrics>> getMetricsByClient(
            @PathVariable String clientId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime since) {
        
        Pageable pageable = PageRequest.of(page, size, Sort.by("timestamp").descending());
        Page<RateLimitMetrics> metrics;
        
        if (since != null) {
            metrics = metricsRepository.findByClientIdAndTimestampAfter(clientId, since, pageable);
        } else {
            metrics = metricsRepository.findByClientId(clientId, pageable);
        }
        
        return ResponseEntity.ok(metrics);
    }

    /**
     * Get rate limit violations
     */
    @GetMapping("/violations")
    public ResponseEntity<Page<RateLimitViolation>> getViolations(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Long ruleId,
            @RequestParam(required = false) String ipAddress,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime since) {
        
        Pageable pageable = PageRequest.of(page, size, Sort.by("timestamp").descending());
        Page<RateLimitViolation> violations;
        
        if (ruleId != null && since != null) {
            violations = violationRepository.findByRuleIdAndTimestampAfter(ruleId, since, pageable);
        } else if (ruleId != null) {
            violations = violationRepository.findByRuleId(ruleId, pageable);
        } else if (ipAddress != null && since != null) {
            violations = violationRepository.findByIpAddressAndTimestampAfter(ipAddress, since, pageable);
        } else if (since != null) {
            violations = violationRepository.findByTimestampAfter(since, pageable);
        } else {
            violations = violationRepository.findAll(pageable);
        }
        
        return ResponseEntity.ok(violations);
    }

    /**
     * Get aggregated statistics
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStatistics(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime since) {
        
        LocalDateTime fromTime = since != null ? since : LocalDateTime.now().minusHours(24);
        
        Map<String, Object> stats = new HashMap<>();
        
        // Total requests
        Long totalAllowed = metricsRepository.sumAllowedRequestsSince(fromTime);
        Long totalBlocked = metricsRepository.sumBlockedRequestsSince(fromTime);
        
        stats.put("totalAllowedRequests", totalAllowed != null ? totalAllowed : 0);
        stats.put("totalBlockedRequests", totalBlocked != null ? totalBlocked : 0);
        stats.put("totalRequests", (totalAllowed != null ? totalAllowed : 0) + (totalBlocked != null ? totalBlocked : 0));
        
        // Block rate
        long total = (totalAllowed != null ? totalAllowed : 0) + (totalBlocked != null ? totalBlocked : 0);
        double blockRate = total > 0 ? (double) (totalBlocked != null ? totalBlocked : 0) / total * 100 : 0;
        stats.put("blockRatePercentage", Math.round(blockRate * 100.0) / 100.0);
        
        // Violations count
        Long violationsCount = violationRepository.countByTimestampAfter(fromTime);
        stats.put("violationsCount", violationsCount != null ? violationsCount : 0);
        
        // Top violated rules
        List<Object[]> topViolatedRules = violationRepository.findTopViolatedRulesSince(fromTime, PageRequest.of(0, 5));
        stats.put("topViolatedRules", topViolatedRules);
        
        // Top violating IPs
        List<Object[]> topViolatingIPs = violationRepository.findTopViolatingIPsSince(fromTime, PageRequest.of(0, 5));
        stats.put("topViolatingIPs", topViolatingIPs);
        
        stats.put("periodStart", fromTime);
        stats.put("periodEnd", LocalDateTime.now());
        
        return ResponseEntity.ok(stats);
    }

    /**
     * Get real-time system health
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> getSystemHealth() {
        Map<String, Object> health = new HashMap<>();
        
        try {
            LocalDateTime lastMinute = LocalDateTime.now().minusMinutes(1);
            LocalDateTime lastHour = LocalDateTime.now().minusHours(1);
            
            // Recent activity
            Long recentViolations = violationRepository.countByTimestampAfter(lastMinute);
            Long hourlyViolations = violationRepository.countByTimestampAfter(lastHour);
            
            health.put("recentViolations", recentViolations != null ? recentViolations : 0);
            health.put("hourlyViolations", hourlyViolations != null ? hourlyViolations : 0);
            
            // System status
            health.put("status", recentViolations != null && recentViolations > 50 ? "HIGH_LOAD" : "NORMAL");
            health.put("timestamp", LocalDateTime.now());
            
            // Memory usage (simplified)
            Runtime runtime = Runtime.getRuntime();
            long totalMemory = runtime.totalMemory();
            long freeMemory = runtime.freeMemory();
            long usedMemory = totalMemory - freeMemory;
            
            health.put("memoryUsage", Map.of(
                "total", totalMemory,
                "used", usedMemory,
                "free", freeMemory,
                "usagePercentage", Math.round((double) usedMemory / totalMemory * 100)
            ));
            
        } catch (Exception e) {
            health.put("status", "ERROR");
            health.put("error", e.getMessage());
        }
        
        return ResponseEntity.ok(health);
    }

    /**
     * Clear old metrics and violations
     */
    @DeleteMapping("/cleanup")
    public ResponseEntity<Map<String, Object>> cleanup(
            @RequestParam(required = false, defaultValue = "7") int violationRetentionDays,
            @RequestParam(required = false, defaultValue = "30") int metricsRetentionDays) {
        
        Map<String, Object> result = new HashMap<>();
        
        try {
            LocalDateTime violationCutoff = LocalDateTime.now().minusDays(violationRetentionDays);
            LocalDateTime metricsCutoff = LocalDateTime.now().minusDays(metricsRetentionDays);
            
            int deletedViolations = violationRepository.deleteByTimestampBefore(violationCutoff);
            int deletedMetrics = metricsRepository.deleteByTimestampBefore(metricsCutoff);
            
            result.put("deletedViolations", deletedViolations);
            result.put("deletedMetrics", deletedMetrics);
            result.put("violationCutoffDate", violationCutoff);
            result.put("metricsCutoffDate", metricsCutoff);
            result.put("status", "SUCCESS");
            
        } catch (Exception e) {
            result.put("status", "ERROR");
            result.put("error", e.getMessage());
        }
        
        return ResponseEntity.ok(result);
    }
}