package com.example.ratelimiter.entity;

import com.example.ratelimiter.enums.RateLimitAlgorithm;
import com.example.ratelimiter.enums.RateLimitScope;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "rate_limit_rules", indexes = {
    @Index(name = "idx_scope_key", columnList = "scope, scopeKey"),
    @Index(name = "idx_api_endpoint", columnList = "apiEndpoint"),
    @Index(name = "idx_enabled", columnList = "enabled")
})
public class RateLimitRule {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false, length = 100)
    private String name;
    
    @Column(length = 500)
    private String description;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RateLimitScope scope;
    
    @Column(length = 255)
    private String scopeKey; // For custom scopes
    
    @Column(length = 255)
    private String apiEndpoint; // For API-specific limits
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RateLimitAlgorithm algorithm;
    
    @Column(nullable = false)
    private Integer requestsPerSecond = 0;
    
    @Column(nullable = false)
    private Integer requestsPerMinute = 0;
    
    @Column(nullable = false)
    private Integer requestsPerHour = 0;
    
    @Column(nullable = false)
    private Integer requestsPerDay = 0;
    
    @Column(nullable = false)
    private Integer burstCapacity = 0;
    
    @Column(nullable = false)
    private Integer windowSizeSeconds = 60;
    
    @Column(nullable = false)
    private Boolean enabled = true;
    
    @Column(nullable = false)
    private Integer priority = 0; // Higher number = higher priority
    
    @Column
    private LocalDateTime createdAt;
    
    @Column
    private LocalDateTime updatedAt;
    
    @Column
    private String createdBy;
    
    @Column
    private String updatedBy;

    public RateLimitRule() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public RateLimitRule(String name, RateLimitScope scope, RateLimitAlgorithm algorithm) {
        this();
        this.name = name;
        this.scope = scope;
        this.algorithm = algorithm;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public RateLimitScope getScope() { return scope; }
    public void setScope(RateLimitScope scope) { this.scope = scope; }

    public String getScopeKey() { return scopeKey; }
    public void setScopeKey(String scopeKey) { this.scopeKey = scopeKey; }

    public String getApiEndpoint() { return apiEndpoint; }
    public void setApiEndpoint(String apiEndpoint) { this.apiEndpoint = apiEndpoint; }

    public RateLimitAlgorithm getAlgorithm() { return algorithm; }
    public void setAlgorithm(RateLimitAlgorithm algorithm) { this.algorithm = algorithm; }

    public Integer getRequestsPerSecond() { return requestsPerSecond; }
    public void setRequestsPerSecond(Integer requestsPerSecond) { this.requestsPerSecond = requestsPerSecond; }

    public Integer getRequestsPerMinute() { return requestsPerMinute; }
    public void setRequestsPerMinute(Integer requestsPerMinute) { this.requestsPerMinute = requestsPerMinute; }

    public Integer getRequestsPerHour() { return requestsPerHour; }
    public void setRequestsPerHour(Integer requestsPerHour) { this.requestsPerHour = requestsPerHour; }

    public Integer getRequestsPerDay() { return requestsPerDay; }
    public void setRequestsPerDay(Integer requestsPerDay) { this.requestsPerDay = requestsPerDay; }

    public Integer getBurstCapacity() { return burstCapacity; }
    public void setBurstCapacity(Integer burstCapacity) { this.burstCapacity = burstCapacity; }

    public Integer getWindowSizeSeconds() { return windowSizeSeconds; }
    public void setWindowSizeSeconds(Integer windowSizeSeconds) { this.windowSizeSeconds = windowSizeSeconds; }

    public Boolean getEnabled() { return enabled; }
    public void setEnabled(Boolean enabled) { this.enabled = enabled; }

    public Integer getPriority() { return priority; }
    public void setPriority(Integer priority) { this.priority = priority; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    @Override
    public String toString() {
        return "RateLimitRule{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", scope=" + scope +
                ", algorithm=" + algorithm +
                ", requestsPerMinute=" + requestsPerMinute +
                ", enabled=" + enabled +
                '}';
    }
}