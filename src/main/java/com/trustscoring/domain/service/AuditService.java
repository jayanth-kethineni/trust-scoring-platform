package com.trustscoring.domain.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trustscoring.domain.model.TrustScore;
import com.trustscoring.infrastructure.persistence.entity.ScoringAuditEntity;
import com.trustscoring.infrastructure.persistence.repository.ScoringAuditRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Asynchronous audit service for scoring decisions.
 * 
 * Why Async?
 * - Hot path can't wait for database writes (would violate 50ms SLA)
 * - Audit trail is not critical for real-time decision (can lag 1-2 seconds)
 * - Batching improves database throughput
 * 
 * Implementation:
 * - In-memory buffer with periodic flush
 * - Batch inserts for efficiency
 * - Retry logic for transient failures
 * 
 * This is a classic example of eventual consistency tradeoff.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {
    
    private final ScoringAuditRepository auditRepository;
    private final ObjectMapper objectMapper;
    
    // In-memory buffer for audit records
    private final ConcurrentLinkedQueue<TrustScore> auditBuffer = new ConcurrentLinkedQueue<>();
    
    /**
     * Add audit record to buffer (non-blocking).
     * 
     * This method returns immediately - actual persistence happens asynchronously.
     */
    @Async
    public void auditAsync(TrustScore score) {
        auditBuffer.offer(score);
        
        // If buffer is getting large, trigger immediate flush
        if (auditBuffer.size() > 100) {
            flushAuditBuffer();
        }
    }
    
    /**
     * Periodic flush of audit buffer to database.
     * 
     * Runs every 1 second to ensure audit lag stays low.
     */
    @Scheduled(fixedDelay = 1000)
    public void scheduledFlush() {
        if (!auditBuffer.isEmpty()) {
            flushAuditBuffer();
        }
    }
    
    /**
     * Flush audit buffer to database with batch insert.
     */
    private void flushAuditBuffer() {
        List<TrustScore> batch = new ArrayList<>();
        
        // Drain buffer into batch
        TrustScore score;
        while ((score = auditBuffer.poll()) != null && batch.size() < 50) {
            batch.add(score);
        }
        
        if (batch.isEmpty()) {
            return;
        }
        
        try {
            // Convert to entities
            List<ScoringAuditEntity> entities = batch.stream()
                    .map(this::toAuditEntity)
                    .toList();
            
            // Batch insert
            auditRepository.saveAll(entities);
            
            log.debug("Flushed {} audit records to database", batch.size());
            
        } catch (Exception e) {
            log.error("Error flushing audit buffer: {}", e.getMessage(), e);
            
            // Put records back in buffer for retry
            batch.forEach(auditBuffer::offer);
        }
    }
    
    /**
     * Convert TrustScore to audit entity.
     */
    private ScoringAuditEntity toAuditEntity(TrustScore score) {
        try {
            // Convert rule results to JSON
            Map<String, Object> ruleResultsMap = objectMapper.convertValue(
                    score.getRuleResults(), 
                    Map.class
            );
            
            return ScoringAuditEntity.builder()
                    .auditId(score.getScoreId())
                    .userId(score.getUserId())
                    .eventId(score.getEventId())
                    .score(score.getScore())
                    .ruleResults(ruleResultsMap)
                    .latencyMs(Math.toIntExact(score.getLatencyMs()))
                    .cacheHit(score.isCacheHit())
                    .scoredAt(score.getScoredAt())
                    .build();
                    
        } catch (Exception e) {
            log.error("Error converting score to audit entity: {}", e.getMessage());
            throw new RuntimeException("Audit conversion failed", e);
        }
    }
}
