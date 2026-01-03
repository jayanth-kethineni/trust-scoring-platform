package com.trustscoring.infrastructure.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * Redis-based cache service implementation with circuit breaker.
 * 
 * Circuit breaker protects against Redis failures - if Redis is down,
 * circuit opens and we fallback to database directly.
 * 
 * This is critical for meeting latency SLA - we can't wait for Redis timeouts.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RedisCacheService implements CacheService {
    
    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;
    
    @Override
    @CircuitBreaker(name = "redis", fallbackMethod = "getFallback")
    public <T> Optional<T> get(String key, Class<T> type) {
        try {
            String value = redisTemplate.opsForValue().get(key);
            if (value == null) {
                return Optional.empty();
            }
            T object = objectMapper.readValue(value, type);
            return Optional.of(object);
        } catch (Exception e) {
            log.error("Error getting from cache: {}", e.getMessage());
            return Optional.empty();
        }
    }
    
    @Override
    @CircuitBreaker(name = "redis", fallbackMethod = "putFallback")
    public <T> void put(String key, T value, long ttl, TimeUnit unit) {
        try {
            String json = objectMapper.writeValueAsString(value);
            redisTemplate.opsForValue().set(key, json, ttl, unit);
        } catch (Exception e) {
            log.error("Error putting to cache: {}", e.getMessage());
            // Don't throw - cache write failure shouldn't fail the request
        }
    }
    
    @Override
    @CircuitBreaker(name = "redis", fallbackMethod = "deleteFallback")
    public void delete(String key) {
        try {
            redisTemplate.delete(key);
        } catch (Exception e) {
            log.error("Error deleting from cache: {}", e.getMessage());
        }
    }
    
    @Override
    @CircuitBreaker(name = "redis", fallbackMethod = "existsFallback")
    public boolean exists(String key) {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(key));
        } catch (Exception e) {
            log.error("Error checking cache existence: {}", e.getMessage());
            return false;
        }
    }
    
    // Fallback methods for circuit breaker
    
    private <T> Optional<T> getFallback(String key, Class<T> type, Exception e) {
        log.warn("Redis circuit breaker open, falling back for get: {}", key);
        return Optional.empty();
    }
    
    private <T> void putFallback(String key, T value, long ttl, TimeUnit unit, Exception e) {
        log.warn("Redis circuit breaker open, skipping cache write: {}", key);
    }
    
    private void deleteFallback(String key, Exception e) {
        log.warn("Redis circuit breaker open, skipping cache delete: {}", key);
    }
    
    private boolean existsFallback(String key, Exception e) {
        log.warn("Redis circuit breaker open, returning false for exists: {}", key);
        return false;
    }
}
