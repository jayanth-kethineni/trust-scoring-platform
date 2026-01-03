package com.trustscoring.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trustscoring.domain.model.TrustScore;
import com.trustscoring.domain.model.UserEvent;
import com.trustscoring.domain.service.ScoringService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Controller tests using MockMvc.
 * 
 * Tests the REST API layer without starting the full application.
 */
@WebMvcTest(ScoringController.class)
class ScoringControllerTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @MockBean
    private ScoringService scoringService;
    
    @Test
    void testScoreUser_Success() throws Exception {
        // Given
        UUID userId = UUID.randomUUID();
        UserEvent event = UserEvent.builder()
                .eventId(UUID.randomUUID())
                .userId(userId)
                .eventType("TRANSACTION")
                .timestamp(Instant.now())
                .build();
        
        TrustScore score = TrustScore.builder()
                .userId(userId)
                .score(75.5)
                .riskLevel("LOW")
                .cacheHit(false)
                .latencyMs(45)
                .build();
        
        when(scoringService.scoreUser(any(UserEvent.class)))
                .thenReturn(score);
        
        // When & Then
        mockMvc.perform(post("/api/v1/scoring/score")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(event)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(userId.toString()))
                .andExpect(jsonPath("$.score").value(75.5))
                .andExpect(jsonPath("$.riskLevel").value("LOW"))
                .andExpect(jsonPath("$.cacheHit").value(false));
    }
    
    @Test
    void testScoreUser_InvalidRequest_ReturnsBadRequest() throws Exception {
        // Given
        String invalidJson = "{\"invalid\": \"data\"}";
        
        // When & Then
        mockMvc.perform(post("/api/v1/scoring/score")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidJson))
                .andExpect(status().isBadRequest());
    }
}
