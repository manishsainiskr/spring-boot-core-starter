package com.starter.core.infrastructure.redis;

import com.starter.core.common.exception.ExternalServiceException;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.features", name = "redis", havingValue = "true")
public class RedisCacheService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final RedisCacheKeyBuilder keyBuilder;
    private final MeterRegistry meterRegistry;

    public <T> Optional<T> get(String namespace, String key, Class<T> type, boolean failOpen) {
        String fullKey = keyBuilder.buildKey(namespace, key);
        try {
            Object value = redisTemplate.opsForValue().get(fullKey);
            if (value == null) {
                meterRegistry.counter("app.cache.miss", "namespace", namespace).increment();
                return Optional.empty();
            }
            meterRegistry.counter("app.cache.hit", "namespace", namespace).increment();
            return Optional.of(type.cast(value));
        } catch (Exception ex) {
            meterRegistry.counter("app.cache.error", "namespace", namespace).increment();
            if (failOpen) {
                log.warn("Redis read failed (fail-open) for key={}: {}", fullKey, ex.getMessage());
                return Optional.empty();
            }
            throw new ExternalServiceException("Redis cache read failed.", ex);
        }
    }

    public void put(String namespace, String key, Object value, Duration ttl, boolean failOpen) {
        String fullKey = keyBuilder.buildKey(namespace, key);
        try {
            redisTemplate.opsForValue().set(fullKey, value, ttl);
        } catch (Exception ex) {
            meterRegistry.counter("app.cache.error", "namespace", namespace).increment();
            if (failOpen) {
                log.warn("Redis write failed (fail-open) for key={}: {}", fullKey, ex.getMessage());
                return;
            }
            throw new ExternalServiceException("Redis cache write failed.", ex);
        }
    }

    public void evict(String namespace, String key) {
        String fullKey = keyBuilder.buildKey(namespace, key);
        try {
            redisTemplate.delete(fullKey);
        } catch (Exception ex) {
            meterRegistry.counter("app.cache.error", "namespace", namespace).increment();
            log.warn("Redis evict failed for key={}: {}", fullKey, ex.getMessage());
        }
    }
}
