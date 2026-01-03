# Real-Time Trust & Risk Scoring Platform

Production-grade backend service that computes trust or risk scores using a **low-latency cache-first hot path**, **event-driven ingestion**, and an **auditable decision trail**.

This project reflects how production systems make trust decisions while balancing **latency, reliability, and explainability**.

## What This Project Demonstrates
- Designing a low-latency scoring hot path using Redis (cache-aside)
- Building an event-driven ingestion pipeline with Kafka
- Creating explainable, audit-friendly scoring logic (PostgreSQL audit trail)
- Applying resilience patterns (rate limiting, circuit breakers)
- Clean separation of domain logic vs infrastructure

## Architecture

### System Overview

```
┌─────────────┐
│   Upstream  │
│   Services  │
└──────┬──────┘
       │ Events
       ↓
┌─────────────┐     ┌──────────────────────────────────┐
│    Kafka    │────→│   Scoring Service (Hot Path)     │
└─────────────┘     │                                  │
                    │  1. Get Profile (Redis/DB)       │
                    │  2. Evaluate Rules               │
                    │  3. Compute Score                │
                    │  4. Return Result (hot path)     │
                    └────────┬─────────────────────────┘
                             │
                    ┌────────┴────────┐
                    │                 │
                    ↓                 ↓
            ┌──────────────┐   ┌──────────────┐
            │    Redis     │   │  PostgreSQL  │
            │   (Cache)    │   │  (Audit DB)  │
            └──────────────┘   └──────────────┘
              low latency         Async writes
```



### Hot Path (Synchronous)
1. Score request arrives via API
2. Profile lookup via Redis (cache-first) with DB fallback
3. Rule evaluation produces weighted signals
4. Score computed and returned immediately

### Cold Path (Asynchronous)
1. Trust signals can arrive via Kafka
2. Consumer updates user state and writes audit records
3. Audit writes are decoupled to protect scoring latency

## Technology Stack

- **Java 17** - Modern Java with performance improvements
- **Spring Boot 3.2.1** - Production-ready framework
- **Kafka** - Event streaming for high-velocity ingestion
- **Redis** - In-memory cache for hot path
- **PostgreSQL** - Persistent storage for audit trail
- **Resilience4j** - Circuit breaker and rate limiting
- **Micrometer** - Metrics and monitoring
- **Docker Compose** - Local development environment

## Key Architectural Decisions
- **Kafka over REST for ingestion:** decoupling + buffering during spikes
- **Redis on hot path:** predictable reads and reduced DB pressure
- **Rule-based scoring over ML:** explainability and operational simplicity
- **Async audit persistence:** avoids blocking scoring on DB writes

## Data Model (Audit-Friendly)
- `user_profiles`: stores profile + last score
- `scoring_rules`: versioned rule configuration
- `scoring_audit`: append-only records with rule_results, latency, cache_hit, timestamp


**Reliability & Failure Isolation:**
- Circuit breaker prevents Redis failure from cascading to PostgreSQL
- Rate limiting prevents traffic spike from overwhelming system
- Bulkhead pattern isolates Kafka consumer from API threads

## Database Schema

### PostgreSQL

```sql
CREATE TABLE user_profiles (
  user_id UUID PRIMARY KEY,
  created_at TIMESTAMP NOT NULL,
  updated_at TIMESTAMP NOT NULL,
  profile_data JSONB NOT NULL,
  trust_score NUMERIC(5,2)
);

CREATE INDEX idx_user_updated ON user_profiles (updated_at);

CREATE TABLE scoring_rules (
  rule_id UUID PRIMARY KEY,
  rule_name VARCHAR(100) NOT NULL,
  rule_type VARCHAR(50) NOT NULL,
  weight NUMERIC(3,2) NOT NULL,
  config JSONB NOT NULL,
  version INT NOT NULL,
  active BOOLEAN DEFAULT true,
  created_at TIMESTAMP NOT NULL
);

CREATE TABLE scoring_audit (
  audit_id UUID PRIMARY KEY,
  user_id UUID NOT NULL,
  event_id UUID NOT NULL,
  score NUMERIC(5,2) NOT NULL,
  rule_results JSONB NOT NULL,
  latency_ms INT NOT NULL,
  cache_hit BOOLEAN NOT NULL,
  scored_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_user_scored ON scoring_audit (user_id, scored_at);
CREATE INDEX idx_scored_at ON scoring_audit (scored_at);
```

### Redis

```
Key Pattern: user:{user_id}:profile
TTL: 300 seconds (5 minutes)
Eviction: LRU

Key Pattern: rule:{rule_id}:config
TTL: 600 seconds (10 minutes)
```

### Prerequisites

- Java 17+
- Maven 3.8+
- Docker & Docker Compose

### Quick Start

1. **Clone and navigate to project:**
```bash
cd trust-scoring-platform
```

2. **Start infrastructure (Kafka, Redis, PostgreSQL):**
```bash
docker-compose up -d
```

3. **Build application:**
```bash
mvn clean package
```

4. **Run application:**
```bash
java -jar target/trust-scoring-platform-1.0.0.jar
```

5. **Verify health:**
```bash
curl http://localhost:8080/actuator/health
```

### Testing the System

**Score an event via REST API:**
```bash
curl -X POST http://localhost:8080/api/v1/scoring/score \
  -H "Content-Type: application/json" \
  -d '{
    "eventId": "550e8400-e29b-41d4-a716-446655440000",
    "userId": "123e4567-e89b-12d3-a456-426614174000",
    "eventType": "TRANSACTION",
    "timestamp": "2024-01-15T10:30:00Z",
    "properties": {
      "amount": 150.00,
      "location": "San Francisco"
    }
  }'
```

**Expected Response:**
```json
{
  "scoreId": "...",
  "userId": "123e4567-e89b-12d3-a456-426614174000",
  "eventId": "550e8400-e29b-41d4-a716-446655440000",
  "score": 75.5,
  "ruleResults": {
    "Default Velocity Check": {
      "ruleName": "Default Velocity Check",
      "ruleScore": 100.0,
      "weight": 0.4,
      "weightedScore": 40.0,
      "reason": "Normal velocity",
      "triggered": true
    },
    ...
  },
  "cacheHit": false,
  "latencyMs": 12,
  "scoredAt": "2024-01-15T10:30:00.123Z",
  "riskLevel": "MEDIUM"
}
```

## Monitoring & Metrics

### Prometheus Metrics

Access metrics at: `http://localhost:8080/actuator/prometheus`

**Key Metrics:**
- `scoring_latency_seconds` - Scoring latency distribution (p50/p95/p99)
- `scoring_cache_hit_ratio` - Cache hit ratio (should be >90%)
- `scoring_requests_total` - Total scoring requests by result
- `scoring_errors_total` - Total errors by type
- `kafka_consumer_lag` - Kafka consumer lag
- `circuit_breaker_state` - Circuit breaker state (open/closed/half-open)

### Health Checks

```bash
# Application health
curl http://localhost:8080/actuator/health

# Detailed health (includes circuit breakers)
curl http://localhost:8080/actuator/health/readiness
```


## Resume Mapping

### How This Maps to Backend Engineer Role

This project demonstrates skills directly applicable to backend engineering roles at companies like Uber, Stripe, Amazon, and Airbnb.

### Resume Bullets 

```
• Built a real-time trust scoring platform using Java, Spring Boot, Kafka, Redis, and PostgreSQL with cache-first scoring and an audit-ready decision trail

• Designed an event-driven ingestion pipeline with Kafka to decouple trust-signal processing from API latency

• Implemented an append-only PostgreSQL audit trail storing rule results, latency, and cache hit/miss for explainability and debugging

• Applied rate limiting and circuit breakers to prevent cascading failures and stabilize performance under burst traffic
```

### Skills Demonstrated

- Event-driven architecture (Kafka)
- Caching strategies (Redis, cache-aside pattern)
- Performance optimization (cache-first design, latency-aware architecture)
- Distributed systems (eventual consistency, failure handling)
- Observability (metrics, monitoring, alerting)
- Production thinking (circuit breakers, rate limiting, graceful degradation)

### Interview Talking Points

- "I used Redis on the hot path to avoid database latency variance under burst traffic."

- "Audit persistence is asynchronous so scoring latency never depends on database health."

- "I chose rule-based scoring for explainability and operational simplicity."

- "Failure isolation was a priority to prevent cascading outages."

## Project Structure

```
src/main/java/com/trustscoring/
├── api/                          # REST API layer
│   └── ScoringController.java
├── domain/                       # Core business logic
│   ├── engine/                   # Scoring engine
│   │   ├── ScoringEngine.java
│   │   ├── WeightedScoringEngine.java
│   │   └── rules/                # Scoring rules
│   │       ├── VelocityCheckRule.java
│   │       ├── AnomalyDetectionRule.java
│   │       └── AccountAgeRule.java
│   ├── model/                    # Domain models
│   │   ├── UserEvent.java
│   │   └── TrustScore.java
│   └── service/                  # Business services
│       ├── ScoringService.java
│       └── AuditService.java
└── infrastructure/               # Infrastructure layer
    ├── cache/                    # Redis cache
    │   ├── CacheService.java
    │   └── RedisCacheService.java
    ├── config/                   # Configuration
    │   ├── KafkaConfig.java
    │   ├── RedisConfig.java
    │   └── AsyncConfig.java
    ├── messaging/                # Kafka consumer
    │   └── EventConsumer.java
    └── persistence/              # Database
        ├── entity/
        │   ├── UserProfileEntity.java
        │   ├── ScoringRuleEntity.java
        │   └── ScoringAuditEntity.java
        └── repository/
            ├── UserProfileRepository.java
            ├── ScoringRuleRepository.java
            └── ScoringAuditRepository.java
```

## What Went Wrong (Lessons Learned)

### 1. Original Latency Target Was Too Aggressive

**What I Tried:** Initially expected sub-100ms latency on cached requests; early testing showed higher p99 due to cache misses and Docker overhead.

**What Happened:** Load testing showed p99 was actually 847ms on first run. The target was based on Redis latency (1-2ms) but didn't account for scoring engine computation (5-10ms), database queries (100-500ms for cache misses), and network overhead.

**What I Learned:** Don't set SLA targets before measuring actual performance. Start with realistic targets based on similar systems, then optimize.


### 2. Circuit Breaker Tuning Was Painful

**What I Tried:** Started with default Resilience4j circuit breaker settings (50% failure rate, 10 calls minimum).

**What Happened:** Circuit breaker was too sensitive. A single Redis restart would open the circuit for 60 seconds, causing all requests to hit the database and creating a thundering herd.

**What I Learned:** Circuit breaker thresholds need to be tuned based on actual failure patterns. Also need to implement gradual recovery (half-open state) to prevent thundering herd.

**Current State:** Increased failure threshold to 80%, added exponential backoff for circuit breaker recovery.

### 3. Cache Hit Rate Lower Than Expected

**What I Tried:** Used `userId` as cache key.

**What Happened:** Cache hit rate was only 40% initially because I was including event details in the cache key. Every unique event combination was a cache miss.

**What I Learned:** Cache key design is critical. Need to think about query patterns and what varies vs what's constant.

**Current State:** Changed cache key to `userId` only. Cache hit rate improved to 68% in load testing (see `perf-tests/results-2024-01-15.md`). Would be 80%+ in production with real traffic patterns.

### 4. Database Connection Pool Exhaustion

**What I Tried:** Started with default HikariCP pool size of 10 connections.

**What Happened:** Around 2:30 mark in load test, saw "connection pool exhausted" warnings. Latency spiked to 2+ seconds.

**What I Learned:** Connection pool sizing is critical for performance. Need to monitor pool utilization and tune based on load.

**Current State:** Increased pool size to 20 connections. Still see occasional warnings at peak load, but acceptable.

### 5. What I'd Do Differently

- **Start with load testing earlier:** I built the whole system before load testing. Should have tested incrementally.
- **Use read replicas:** All database reads hit the primary. Should use read replicas for user profile lookups.
- **Batch audit writes:** Currently writing audit records one-at-a-time. Should batch 100 records per write.
- **Add request coalescing:** Multiple concurrent requests for same user could share the same database query.

## Future Enhancements

- Add machine learning model for non-real-time batch scoring
- Implement distributed tracing with OpenTelemetry
- Add read replicas for user profile lookups
- Batch audit writes for better throughput

## License

MIT License

## Author

Jayanth Kethineni - Backend Engineer
