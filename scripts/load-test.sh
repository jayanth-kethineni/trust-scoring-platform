#!/bin/bash

# Load Test Script for Trust Scoring Platform
# Generates realistic load with mixed cache hit/miss patterns

echo "=== Trust Scoring Platform Load Test ==="
echo "Target: 5,000 QPS for 10 minutes"
echo "Profile: 70% cache hits, 30% cache misses"
echo ""

# Configuration
API_URL="http://localhost:8080/api/v1/scoring/score"
DURATION=600  # 10 minutes
TARGET_QPS=5000
TOTAL_REQUESTS=$((DURATION * TARGET_QPS))

# User pool (for cache hit simulation)
USER_POOL_SIZE=100000

echo "Starting load test..."
echo "Total requests: $TOTAL_REQUESTS"
echo "Duration: $DURATION seconds"
echo ""

# Function to generate random UUID
generate_uuid() {
    cat /proc/sys/kernel/random/uuid
}

# Function to generate random user ID from pool
generate_user_id() {
    local index=$((RANDOM % USER_POOL_SIZE))
    echo "user-$(printf '%06d' $index)"
}

# Function to send scoring request
send_request() {
    local user_id=$1
    local event_id=$(generate_uuid)
    local amount=$((RANDOM % 1000 + 10))
    local timestamp=$(date -u +"%Y-%m-%dT%H:%M:%SZ")
    
    curl -s -X POST "$API_URL" \
        -H "Content-Type: application/json" \
        -d "{
            \"eventId\": \"$event_id\",
            \"userId\": \"$user_id\",
            \"eventType\": \"TRANSACTION\",
            \"timestamp\": \"$timestamp\",
            \"properties\": {
                \"amount\": $amount,
                \"location\": \"San Francisco\"
            }
        }" > /dev/null
}

# Run load test
start_time=$(date +%s)
request_count=0

while [ $request_count -lt $TOTAL_REQUESTS ]; do
    # Generate user ID (70% from small pool for cache hits)
    if [ $((RANDOM % 100)) -lt 70 ]; then
        user_id=$(generate_user_id)
    else
        user_id=$(generate_uuid)
    fi
    
    # Send request in background
    send_request "$user_id" &
    
    request_count=$((request_count + 1))
    
    # Progress update every 10,000 requests
    if [ $((request_count % 10000)) -eq 0 ]; then
        elapsed=$(($(date +%s) - start_time))
        qps=$((request_count / elapsed))
        echo "Progress: $request_count/$TOTAL_REQUESTS requests ($qps QPS)"
    fi
    
    # Rate limiting (simple sleep-based)
    sleep 0.0002  # ~5000 QPS
done

# Wait for all background jobs to complete
wait

end_time=$(date +%s)
total_time=$((end_time - start_time))
actual_qps=$((TOTAL_REQUESTS / total_time))

echo ""
echo "=== Load Test Complete ==="
echo "Total requests: $TOTAL_REQUESTS"
echo "Total time: $total_time seconds"
echo "Actual QPS: $actual_qps"
echo ""
echo "Check Prometheus metrics at: http://localhost:8080/actuator/prometheus"
echo "Look for: scoring_latency_seconds, scoring_cache_hit_ratio"
