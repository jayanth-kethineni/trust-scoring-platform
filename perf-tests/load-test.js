import http from 'k6/http';
import { check, sleep } from 'k6';
import { Rate, Trend } from 'k6/metrics';

// Custom metrics
const errorRate = new Rate('errors');
const cacheHitRate = new Rate('cache_hits');
const latencyTrend = new Trend('latency_ms');

// Load test configuration
// Started with 100 VUs but that was too aggressive for my laptop
// Settled on 50 VUs which gives ~500-800 RPS
export const options = {
    stages: [
        { duration: '30s', target: 10 },  // Ramp up to 10 VUs
        { duration: '1m', target: 50 },   // Ramp up to 50 VUs
        { duration: '3m', target: 50 },   // Stay at 50 VUs
        { duration: '30s', target: 0 },   // Ramp down
    ],
    thresholds: {
        'http_req_duration': ['p(95)<500', 'p(99)<1000'], // Target SLA
        'errors': ['rate<0.05'], // Less than 5% errors
    },
};

// Test data - mix of users to test cache behavior
const userIds = [
    '123e4567-e89b-12d3-a456-426614174000',
    '223e4567-e89b-12d3-a456-426614174001',
    '323e4567-e89b-12d3-a456-426614174002',
    '423e4567-e89b-12d3-a456-426614174003',
    '523e4567-e89b-12d3-a456-426614174004',
];

export default function () {
    // Randomly select user (some will hit cache, some won't)
    const userId = userIds[Math.floor(Math.random() * userIds.length)];
    
    const payload = JSON.stringify({
        eventId: generateUUID(),
        userId: userId,
        eventType: 'TRANSACTION',
        timestamp: new Date().toISOString(),
        properties: {
            amount: Math.random() * 1000,
            location: 'San Francisco'
        }
    });
    
    const params = {
        headers: {
            'Content-Type': 'application/json',
        },
    };
    
    const res = http.post('http://localhost:8080/api/v1/scoring/score', payload, params);
    
    // Check response
    const success = check(res, {
        'status is 200': (r) => r.status === 200,
        'has score': (r) => r.json('score') !== undefined,
    });
    
    errorRate.add(!success);
    
    if (success && res.json()) {
        const body = res.json();
        cacheHitRate.add(body.cacheHit === true);
        latencyTrend.add(body.latencyMs || 0);
    }
    
    // Small sleep to simulate real user behavior
    sleep(0.1);
}

function generateUUID() {
    return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, function(c) {
        const r = Math.random() * 16 | 0;
        const v = c === 'x' ? r : (r & 0x3 | 0x8);
        return v.toString(16);
    });
}
