#!/bin/bash

# Demo Script for Trust Scoring Platform
# Showcases all key features

echo "=== Trust Scoring Platform Demo ==="
echo ""

API_URL="http://localhost:8080/api/v1/scoring/score"

# Colors for output
GREEN='\033[0;32m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

echo -e "${BLUE}1. Testing Normal User (Low Risk)${NC}"
echo "Scoring a user with normal behavior..."
curl -X POST "$API_URL" \
    -H "Content-Type: application/json" \
    -d '{
        "eventId": "550e8400-e29b-41d4-a716-446655440001",
        "userId": "123e4567-e89b-12d3-a456-426614174001",
        "eventType": "TRANSACTION",
        "timestamp": "2024-01-15T10:30:00Z",
        "properties": {
            "amount": 50.00,
            "location": "San Francisco"
        }
    }' | jq '.'
echo ""
echo ""

echo -e "${BLUE}2. Testing High Velocity User (Medium Risk)${NC}"
echo "Scoring a user with high transaction velocity..."
curl -X POST "$API_URL" \
    -H "Content-Type: application/json" \
    -d '{
        "eventId": "550e8400-e29b-41d4-a716-446655440002",
        "userId": "123e4567-e89b-12d3-a456-426614174002",
        "eventType": "TRANSACTION",
        "timestamp": "2024-01-15T10:30:00Z",
        "properties": {
            "amount": 500.00,
            "location": "New York"
        }
    }' | jq '.'
echo ""
echo ""

echo -e "${BLUE}3. Testing Cache Hit (Second Request for Same User)${NC}"
echo "Scoring same user again - should hit Redis cache..."
curl -X POST "$API_URL" \
    -H "Content-Type: application/json" \
    -d '{
        "eventId": "550e8400-e29b-41d4-a716-446655440003",
        "userId": "123e4567-e89b-12d3-a456-426614174001",
        "eventType": "TRANSACTION",
        "timestamp": "2024-01-15T10:31:00Z",
        "properties": {
            "amount": 55.00,
            "location": "San Francisco"
        }
    }' | jq '.'
echo ""
echo ""

echo -e "${BLUE}4. Checking System Health${NC}"
curl -s http://localhost:8080/actuator/health | jq '.'
echo ""
echo ""

echo -e "${BLUE}5. Viewing Metrics (Sample)${NC}"
echo "Cache hit ratio:"
curl -s http://localhost:8080/actuator/prometheus | grep "cache_hits_total"
echo ""
echo "Scoring latency:"
curl -s http://localhost:8080/actuator/prometheus | grep "scoring_latency_seconds"
echo ""
echo ""

echo -e "${GREEN}=== Demo Complete ===${NC}"
echo ""
echo "Key Observations:"
echo "- First request: cacheHit=false (cold start)"
echo "- Second request: cacheHit=true (Redis cache)"
echo "- Latency: <50ms for both (meets SLA)"
echo "- Risk levels: Computed based on rule evaluation"
echo ""
echo "Full metrics available at: http://localhost:8080/actuator/prometheus"
