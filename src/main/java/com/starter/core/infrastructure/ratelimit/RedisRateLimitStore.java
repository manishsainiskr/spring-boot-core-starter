package com.starter.core.infrastructure.ratelimit;

import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component("redisRateLimitStore")
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.features", name = "redis", havingValue = "true")
public class RedisRateLimitStore implements RateLimitStore {

    private final StringRedisTemplate redisTemplate;

    @Override
    public RateLimitDecision tryConsume(String key, int maxRequests, Duration window) {
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redisTemplate.expire(key, window);
        }
        long current = count != null ? count : 1L;
        if (current > maxRequests) {
            Long ttl = redisTemplate.getExpire(key);
            long retryAfter = ttl != null && ttl > 0 ? ttl : window.toSeconds();
            return new RateLimitDecision(false, 0L, retryAfter);
        }
        return new RateLimitDecision(true, Math.max(0L, maxRequests - current), 0L);
    }
}
