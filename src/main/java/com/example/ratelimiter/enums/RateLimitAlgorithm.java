package com.example.ratelimiter.enums;

/**
 * Rate limiting algorithms
 */
public enum RateLimitAlgorithm {
    TOKEN_BUCKET("Token Bucket", "Allows burst traffic up to bucket capacity"),
    LEAKY_BUCKET("Leaky Bucket", "Smooths out traffic at a constant rate"),
    FIXED_WINDOW("Fixed Window", "Simple counter reset at fixed intervals"),
    SLIDING_WINDOW_LOG("Sliding Window Log", "Precise tracking with request timestamps"),
    SLIDING_WINDOW_COUNTER("Sliding Window Counter", "Approximation using sub-windows");

    private final String displayName;
    private final String description;

    RateLimitAlgorithm(String displayName, String description) {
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