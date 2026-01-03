package com.trustscoring.infrastructure.cache;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Cache service interface for Redis operations.
 * 
 * Provides cache-aside pattern with circuit breaker protection.
 */
public interface CacheService {
    
    /**
     * Get value from cache
     */
    <T> Optional<T> get(String key, Class<T> type);
    
    /**
     * Put value into cache with TTL
     */
    <T> void put(String key, T value, long ttl, TimeUnit unit);
    
    /**
     * Delete value from cache
     */
    void delete(String key);
    
    /**
     * Check if key exists in cache
     */
    boolean exists(String key);
    
    /**
     * Generate cache key for user profile
     */
    default String userProfileKey(UUID userId) {
        return "user:" + userId + ":profile";
    }
    
    /**
     * Generate cache key for rule config
     */
    default String ruleConfigKey(UUID ruleId) {
        return "rule:" + ruleId + ":config";
    }
    
    /**
     * Generate cache key for velocity tracking
     */
    default String velocityKey(UUID userId, String window) {
        return "user:" + userId + ":velocity:" + window;
    }
}
