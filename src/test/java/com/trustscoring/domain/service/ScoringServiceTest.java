package com.trustscoring.domain.service;

import com.trustscoring.domain.engine.ScoringEngine;
import com.trustscoring.domain.model.TrustScore;
import com.trustscoring.domain.model.UserEvent;
import com.trustscoring.infrastructure.cache.CacheService;
import com.trustscoring.infrastructure.persistence.entity.UserProfileEntity;
import com.trustscoring.infrastructure.persistence.repository.UserProfileRepository;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for ScoringService.
 * 
 * Tests the hot path (cache hit) and cold path (cache miss) scenarios.
 */
@ExtendWith(MockitoExtension.class)
class ScoringServiceTest {
    
    @Mock
    private ScoringEngine scoringEngine;
    
    @Mock
    private CacheService cacheService;
    
    @Mock
    private UserProfileRepository userProfileRepository;
    
    @Mock
    private AuditService auditService;
    
    private MeterRegistry meterRegistry;
    private ScoringService scoringService;
    
    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        scoringService = new ScoringService(
                scoringEngine,
                cacheService,
                userProfileRepository,
                auditService,
                meterRegistry
        );
    }
    
    @Test
    void testScoreUser_CacheHit() {
        // Given
        UUID userId = UUID.randomUUID();
        UserEvent event = createTestEvent(userId);
        
        TrustScore cachedScore = TrustScore.builder()
                .userId(userId)
                .score(75.5)
                .riskLevel("LOW")
                .build();
        
        when(cacheService.get(anyString(), eq(TrustScore.class)))
                .thenReturn(Optional.of(cachedScore));
        
        // When
        TrustScore result = scoringService.scoreUser(event);
        
        // Then
        assertNotNull(result);
        assertEquals(75.5, result.getScore());
        assertEquals("LOW", result.getRiskLevel());
        assertTrue(result.isCacheHit());
        
        // Verify cache was checked
        verify(cacheService).get(anyString(), eq(TrustScore.class));
        
        // Verify scoring engine was NOT called (cache hit)
        verify(scoringEngine, never()).computeScore(any(), any());
        
        // Verify audit was still called (even for cache hits)
        verify(auditService).auditScoring(any(), any());
    }
    
    @Test
    void testScoreUser_CacheMiss() {
        // Given
        UUID userId = UUID.randomUUID();
        UserEvent event = createTestEvent(userId);
        
        UserProfileEntity profile = UserProfileEntity.builder()
                .userId(userId)
                .accountAge(30)
                .transactionCount(100)
                .build();
        
        TrustScore computedScore = TrustScore.builder()
                .userId(userId)
                .score(82.0)
                .riskLevel("LOW")
                .build();
        
        when(cacheService.get(anyString(), eq(TrustScore.class)))
                .thenReturn(Optional.empty());
        when(userProfileRepository.findById(userId))
                .thenReturn(Optional.of(profile));
        when(scoringEngine.computeScore(any(), any()))
                .thenReturn(computedScore);
        
        // When
        TrustScore result = scoringService.scoreUser(event);
        
        // Then
        assertNotNull(result);
        assertEquals(82.0, result.getScore());
        assertEquals("LOW", result.getRiskLevel());
        assertFalse(result.isCacheHit());
        
        // Verify cache was checked
        verify(cacheService).get(anyString(), eq(TrustScore.class));
        
        // Verify scoring engine was called
        verify(scoringEngine).computeScore(eq(event), eq(profile));
        
        // Verify result was cached
        verify(cacheService).set(anyString(), eq(computedScore), anyLong());
        
        // Verify audit was called
        verify(auditService).auditScoring(eq(event), eq(computedScore));
    }
    
    @Test
    void testScoreUser_NewUser() {
        // Given
        UUID userId = UUID.randomUUID();
        UserEvent event = createTestEvent(userId);
        
        TrustScore defaultScore = TrustScore.builder()
                .userId(userId)
                .score(50.0)
                .riskLevel("MEDIUM")
                .build();
        
        when(cacheService.get(anyString(), eq(TrustScore.class)))
                .thenReturn(Optional.empty());
        when(userProfileRepository.findById(userId))
                .thenReturn(Optional.empty());
        when(scoringEngine.computeScore(eq(event), isNull()))
                .thenReturn(defaultScore);
        
        // When
        TrustScore result = scoringService.scoreUser(event);
        
        // Then
        assertNotNull(result);
        assertEquals(50.0, result.getScore());
        assertEquals("MEDIUM", result.getRiskLevel());
        
        // Verify scoring engine was called with null profile
        verify(scoringEngine).computeScore(eq(event), isNull());
    }
    
    @Test
    void testScoreUser_CacheFailure_FallbackToDatabase() {
        // Given
        UUID userId = UUID.randomUUID();
        UserEvent event = createTestEvent(userId);
        
        UserProfileEntity profile = UserProfileEntity.builder()
                .userId(userId)
                .accountAge(30)
                .transactionCount(100)
                .build();
        
        TrustScore computedScore = TrustScore.builder()
                .userId(userId)
                .score(82.0)
                .riskLevel("LOW")
                .build();
        
        // Simulate cache failure
        when(cacheService.get(anyString(), eq(TrustScore.class)))
                .thenThrow(new RuntimeException("Redis connection failed"));
        when(userProfileRepository.findById(userId))
                .thenReturn(Optional.of(profile));
        when(scoringEngine.computeScore(any(), any()))
                .thenReturn(computedScore);
        
        // When
        TrustScore result = scoringService.scoreUser(event);
        
        // Then
        assertNotNull(result);
        assertEquals(82.0, result.getScore());
        
        // Verify scoring engine was still called (fallback)
        verify(scoringEngine).computeScore(eq(event), eq(profile));
    }
    
    private UserEvent createTestEvent(UUID userId) {
        return UserEvent.builder()
                .eventId(UUID.randomUUID())
                .userId(userId)
                .eventType("TRANSACTION")
                .timestamp(Instant.now())
                .build();
    }
}
