package com.example.ratelimiter.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "rate_limit_metrics", indexes = {
    @Index(name = "idx_timestamp", columnList = "timestamp"),
    @Index(name = "idx_rule_id", columnList = "ruleId"),
    @Index(name = "idx_client_id", columnList = "clientId")
})
public class RateLimitMetrics {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private Long ruleId;
    
    @Column(nullable = false, length = 255)
    private String clientId;
    
    @Column(nullable = false)
    private LocalDateTime timestamp;
    
    @Column(nullable = false)
    private Long totalRequests = 0L;
    
    @Column(nullable = false)
    private Long allowedRequests = 0L;
    
    @Column(nullable = false)
    private Long blockedRequests = 0L;
    
    @Column(nullable = false)
    private Double utilizationPercentage = 0.0;
    
    @Column
    private Long averageResponseTime;
    
    @Column
    private Long peakRequestsPerSecond;
    
    @Column
    private LocalDateTime windowStart;
    
    @Column
    private LocalDateTime windowEnd;

    public RateLimitMetrics() {
        this.timestamp = LocalDateTime.now();
    }

    public RateLimitMetrics(Long ruleId, String clientId) {
        this();
        this.ruleId = ruleId;
        this.clientId = clientId;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getRuleId() { return ruleId; }
    public void setRuleId(Long ruleId) { this.ruleId = ruleId; }

    public String getClientId() { return clientId; }
    public void setClientId(String clientId) { this.clientId = clientId; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    public Long getTotalRequests() { return totalRequests; }
    public void setTotalRequests(Long totalRequests) { this.totalRequests = totalRequests; }

    public Long getAllowedRequests() { return allowedRequests; }
    public void setAllowedRequests(Long allowedRequests) { this.allowedRequests = allowedRequests; }

    public Long getBlockedRequests() { return blockedRequests; }
    public void setBlockedRequests(Long blockedRequests) { this.blockedRequests = blockedRequests; }

    public Double getUtilizationPercentage() { return utilizationPercentage; }
    public void setUtilizationPercentage(Double utilizationPercentage) { this.utilizationPercentage = utilizationPercentage; }

    public Long getAverageResponseTime() { return averageResponseTime; }
    public void setAverageResponseTime(Long averageResponseTime) { this.averageResponseTime = averageResponseTime; }

    public Long getPeakRequestsPerSecond() { return peakRequestsPerSecond; }
    public void setPeakRequestsPerSecond(Long peakRequestsPerSecond) { this.peakRequestsPerSecond = peakRequestsPerSecond; }

    public LocalDateTime getWindowStart() { return windowStart; }
    public void setWindowStart(LocalDateTime windowStart) { this.windowStart = windowStart; }

    public LocalDateTime getWindowEnd() { return windowEnd; }
    public void setWindowEnd(LocalDateTime windowEnd) { this.windowEnd = windowEnd; }

    public void incrementTotalRequests() {
        this.totalRequests++;
    }

    public void incrementAllowedRequests() {
        this.allowedRequests++;
        incrementTotalRequests();
    }

    public void incrementBlockedRequests() {
        this.blockedRequests++;
        incrementTotalRequests();
    }

    public void calculateUtilizationPercentage() {
        if (totalRequests > 0) {
            this.utilizationPercentage = (double) allowedRequests / totalRequests * 100;
        }
    }

    @Override
    public String toString() {
        return "RateLimitMetrics{" +
                "id=" + id +
                ", ruleId=" + ruleId +
                ", clientId='" + clientId + '\'' +
                ", totalRequests=" + totalRequests +
                ", allowedRequests=" + allowedRequests +
                ", blockedRequests=" + blockedRequests +
                ", utilizationPercentage=" + utilizationPercentage +
                '}';
    }
}