package com.example.ratelimiter.enums;

/**
 * Rate limiting scopes
 */
public enum RateLimitScope {
    GLOBAL("Global", "Applied to all requests across the system"),
    USER("User", "Applied per authenticated user"),
    IP("IP Address", "Applied per client IP address"),
    API("API Endpoint", "Applied per specific API endpoint"),
    CUSTOM("Custom", "Applied using custom key logic");

    private final String displayName;
    private final String description;

    RateLimitScope(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }
}