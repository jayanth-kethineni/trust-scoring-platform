package com.trustscoring.api;

import com.trustscoring.domain.model.TrustScore;
import com.trustscoring.domain.model.UserEvent;
import com.trustscoring.domain.service.ScoringService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

/**
 * REST API for trust scoring.
 * 
 * Provides HTTP endpoint for scoring (in addition to Kafka ingestion).
 * Useful for testing and synchronous scoring requests.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/scoring")
@RequiredArgsConstructor
public class ScoringController {
    
    private final ScoringService scoringService;
    
    /**
     * Score a user event synchronously.
     * 
     * POST /api/v1/scoring/score
     * 
     * Request body: UserEvent
     * Response: TrustScore
     */
    @PostMapping("/score")
    public ResponseEntity<TrustScore> scoreEvent(@Valid @RequestBody UserEvent event) {
        log.info("Received scoring request for user {} event {}", event.getUserId(), event.getEventId());
        
        TrustScore score = scoringService.scoreEvent(event);
        
        return ResponseEntity.ok(score);
    }
    
    /**
     * Health check endpoint.
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("OK");
    }
}
