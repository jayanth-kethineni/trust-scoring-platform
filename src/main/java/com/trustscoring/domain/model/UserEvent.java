package com.trustscoring.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Domain model representing a user event to be scored.
 * 
 * Events are ingested from Kafka and trigger real-time trust scoring.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserEvent {
    
    private UUID eventId;
    private UUID userId;
    private String eventType;
    private Instant timestamp;
    private Map<String, Object> properties;
    
    /**
     * Get a property value by key
     */
    public Object getProperty(String key) {
        return properties != null ? properties.get(key) : null;
    }
    
    /**
     * Get a property value as String
     */
    public String getPropertyAsString(String key) {
        Object value = getProperty(key);
        return value != null ? value.toString() : null;
    }
    
    /**
     * Get a property value as Double
     */
    public Double getPropertyAsDouble(String key) {
        Object value = getProperty(key);
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        return null;
    }
}
