package com.example.ratelimiter.entity;

import com.example.ratelimiter.enums.RateLimitAlgorithm;
import com.example.ratelimiter.enums.RateLimitScope;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "rate_limit_violations", indexes = {
    @Index(name = "idx_timestamp", columnList = "timestamp"),
    @Index(name = "idx_client_id", columnList = "clientId"),
    @Index(name = "idx_endpoint", columnList = "endpoint"),
    @Index(name = "idx_rule_id", columnList = "ruleId")
})
public class RateLimitViolation {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private Long ruleId;
    
    @Column(nullable = false, length = 255)
    private String clientId; // IP address or user ID
    
    @Column(length = 255)
    private String endpoint;
    
    @Enumerated(EnumType.STRING)
    private RateLimitScope scope;
    
    @Enumerated(EnumType.STRING)
    private RateLimitAlgorithm algorithm;
    
    @Column(nullable = false)
    private Integer requestCount;
    
    @Column(nullable = false)
    private Integer limitValue;
    
    @Column(nullable = false)
    private LocalDateTime timestamp;
    
    @Column(length = 45)
    private String ipAddress;
    
    @Column(length = 500)
    private String userAgent;
    
    @Column(length = 500)
    private String requestPath;
    
    @Column(length = 10)
    private String httpMethod;
    
    @Column(length = 1000)
    private String additionalInfo;

    public RateLimitViolation() {
        this.timestamp = LocalDateTime.now();
    }

    public RateLimitViolation(Long ruleId, String clientId, String endpoint) {
        this();
        this.ruleId = ruleId;
        this.clientId = clientId;
        this.endpoint = endpoint;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getRuleId() { return ruleId; }
    public void setRuleId(Long ruleId) { this.ruleId = ruleId; }

    public String getClientId() { return clientId; }
    public void setClientId(String clientId) { this.clientId = clientId; }

    public String getEndpoint() { return endpoint; }
    public void setEndpoint(String endpoint) { this.endpoint = endpoint; }

    public RateLimitScope getScope() { return scope; }
    public void setScope(RateLimitScope scope) { this.scope = scope; }

    public RateLimitAlgorithm getAlgorithm() { return algorithm; }
    public void setAlgorithm(RateLimitAlgorithm algorithm) { this.algorithm = algorithm; }

    public Integer getRequestCount() { return requestCount; }
    public void setRequestCount(Integer requestCount) { this.requestCount = requestCount; }

    public Integer getLimitValue() { return limitValue; }
    public void setLimitValue(Integer limitValue) { this.limitValue = limitValue; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }

    public String getUserAgent() { return userAgent; }
    public void setUserAgent(String userAgent) { this.userAgent = userAgent; }

    public String getRequestPath() { return requestPath; }
    public void setRequestPath(String requestPath) { this.requestPath = requestPath; }

    public String getHttpMethod() { return httpMethod; }
    public void setHttpMethod(String httpMethod) { this.httpMethod = httpMethod; }

    public String getAdditionalInfo() { return additionalInfo; }
    public void setAdditionalInfo(String additionalInfo) { this.additionalInfo = additionalInfo; }

    @Override
    public String toString() {
        return "RateLimitViolation{" +
                "id=" + id +
                ", ruleId=" + ruleId +
                ", clientId='" + clientId + '\'' +
                ", endpoint='" + endpoint + '\'' +
                ", requestCount=" + requestCount +
                ", limitValue=" + limitValue +
                ", timestamp=" + timestamp +
                '}';
    }
}