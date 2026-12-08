package com.starter.core.infrastructure.redis;

import com.starter.core.config.AppProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
public class RedisCacheKeyBuilder {

    private final AppProperties appProperties;

    public String buildKey(String namespace, String key) {
        return buildTenantKey(null, namespace, key);
    }

    public String buildTenantKey(String tenantId, String namespace, String key) {
        String appPrefix = sanitizeSegment(appProperties.getName());
        String tenantSegment = StringUtils.hasText(tenantId) ? sanitizeSegment(tenantId) : "global";
        return String.join(
                ":", appPrefix, tenantSegment, sanitizeSegment(namespace), sanitizeSegment(key));
    }

    private String sanitizeSegment(String value) {
        if (!StringUtils.hasText(value)) {
            return "default";
        }
        return value.trim().replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
