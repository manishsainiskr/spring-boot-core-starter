package com.starter.core.infrastructure.ratelimit;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnMissingBean(name = "redisRateLimitStore")
public class InMemoryRateLimitStore implements RateLimitStore {

    private static final int EVICTION_THRESHOLD = 10_000;

    private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();

    @Override
    public RateLimitDecision tryConsume(String key, int maxRequests, Duration window) {
        Instant now = Instant.now();
        if (counters.size() > EVICTION_THRESHOLD) {
            counters.entrySet().removeIf(entry -> entry.getValue().windowEnd().isBefore(now));
        }

        WindowCounter counter =
                counters.compute(
                        key,
                        (k, existing) -> {
                            if (existing == null || existing.windowEnd().isBefore(now)) {
                                return new WindowCounter(1, now.plus(window));
                            }
                            return new WindowCounter(existing.count() + 1, existing.windowEnd());
                        });
        if (counter.count() > maxRequests) {
            long retryAfter = Math.max(1L, Duration.between(now, counter.windowEnd()).getSeconds());
            return new RateLimitDecision(false, 0L, retryAfter);
        }
        return new RateLimitDecision(true, Math.max(0L, maxRequests - counter.count()), 0L);
    }

    private record WindowCounter(int count, Instant windowEnd) {}
}
