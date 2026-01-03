package com.trustscoring;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Real-Time Trust & Risk Scoring Platform
 * 
 * Production-grade backend service that computes trust/risk scores for users or transactions
 * under strict latency constraints (p99 < 50ms).
 * 
 * Architecture:
 * - Event ingestion via Kafka
 * - Cache-first hot path using Redis
 * - Asynchronous audit persistence to PostgreSQL
 * - Circuit breakers and rate limiting
 * - Prometheus metrics exposed
 * 
 * Scale Targets:
 * - 1,000 QPS sustained (5,000 QPS peak)
 * - 100M events/day
 * - p99 latency < 50ms
 * - 99.9% availability
 */
@SpringBootApplication
@EnableAsync
@EnableScheduling
public class TrustScoringApplication {

    public static void main(String[] args) {
        SpringApplication.run(TrustScoringApplication.class, args);
    }
}
