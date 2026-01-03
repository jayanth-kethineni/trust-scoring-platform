package com.trustscoring.infrastructure.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trustscoring.domain.model.UserEvent;
import com.trustscoring.domain.service.ScoringService;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.annotation.DirtiesContext;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Integration test for Kafka consumer.
 * 
 * Uses embedded Kafka to test end-to-end message processing.
 * This test was tricky to get working - had to figure out the right
 * Spring Boot Test configuration for embedded Kafka.
 */
@SpringBootTest
@DirtiesContext
@EmbeddedKafka(partitions = 1, topics = {"user-events"})
class EventConsumerIntegrationTest {
    
    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @MockBean
    private ScoringService scoringService;
    
    @Test
    void testConsumeEvent_Success() throws Exception {
        // Given
        UserEvent event = UserEvent.builder()
                .eventId(UUID.randomUUID())
                .userId(UUID.randomUUID())
                .eventType("TRANSACTION")
                .timestamp(Instant.now())
                .build();
        
        String eventJson = objectMapper.writeValueAsString(event);
        
        // When
        kafkaTemplate.send(new ProducerRecord<>("user-events", event.getUserId().toString(), eventJson));
        
        // Then
        // Wait for async processing (Kafka consumer)
        TimeUnit.SECONDS.sleep(2);
        
        // Verify scoring service was called
        verify(scoringService, timeout(5000).atLeastOnce()).scoreUser(any(UserEvent.class));
    }
    
    @Test
    void testConsumeEvent_MalformedJson_DoesNotCrash() throws Exception {
        // Given
        String malformedJson = "{invalid json}";
        
        // When
        kafkaTemplate.send(new ProducerRecord<>("user-events", "test-key", malformedJson));
        
        // Then
        // Wait for async processing
        TimeUnit.SECONDS.sleep(2);
        
        // Verify scoring service was NOT called (malformed event)
        verify(scoringService, never()).scoreUser(any());
        
        // Consumer should log error but not crash
        // (In real test, we'd verify error logging)
    }
}
