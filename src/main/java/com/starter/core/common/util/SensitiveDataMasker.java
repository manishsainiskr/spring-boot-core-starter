package com.starter.core.common.util;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class SensitiveDataMasker {

    private static final String REDACTED = "[REDACTED]";
    private static final Set<String> SENSITIVE_KEYS =
            Set.of(
                    "password",
                    "passwordhash",
                    "currentpassword",
                    "newpassword",
                    "token",
                    "accesstoken",
                    "refreshtoken",
                    "refreshtokenhash",
                    "secret",
                    "servicesecret",
                    "otp",
                    "codehash",
                    "authorization",
                    "cookie");

    private SensitiveDataMasker() {}

    public static Map<String, Object> maskMap(Map<String, ?> source) {
        if (source == null) {
            return null;
        }
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<String, ?> entry : source.entrySet()) {
            String key = entry.getKey();
            if (isSensitiveKey(key)) {
                result.put(key, REDACTED);
            } else {
                result.put(key, maskValue(entry.getValue()));
            }
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private static Object maskValue(Object value) {
        if (value instanceof Map<?, ?> nestedMap) {
            return maskMap((Map<String, ?>) nestedMap);
        }
        if (value instanceof List<?> list) {
            return list.stream().map(SensitiveDataMasker::maskValue).toList();
        }
        return value;
    }

    public static boolean isSensitiveKey(String key) {
        if (key == null) {
            return false;
        }
        String normalized = key.toLowerCase().replaceAll("[^a-z0-9]", "");
        return SENSITIVE_KEYS.contains(normalized);
    }
}
