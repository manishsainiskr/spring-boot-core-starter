package com.starter.core.infrastructure.ratelimit;

import java.time.Duration;

public interface RateLimitStore {

    RateLimitDecision tryConsume(String key, int maxRequests, Duration window);

    record RateLimitDecision(boolean allowed, long remaining, long retryAfterSeconds) {}
}
