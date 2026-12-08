package com.starter.core.modules.audit.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class SensitiveDataMasker {

    private static final String MASK = "***REDACTED***";
    private static final Set<String> SENSITIVE_KEYS =
            Set.of(
                    "password",
                    "newpassword",
                    "currentpassword",
                    "passwordhash",
                    "secret",
                    "servicesecret",
                    "token",
                    "accesstoken",
                    "refreshtoken",
                    "otp",
                    "code",
                    "apikey",
                    "authorization",
                    "cookie",
                    "ssn",
                    "creditcard");

    public Map<String, Object> maskMap(Map<String, Object> input) {
        if (input == null) {
            return null;
        }
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : input.entrySet()) {
            String key = entry.getKey();
            if (isSensitiveKey(key)) {
                result.put(key, MASK);
            } else {
                result.put(key, maskValue(entry.getValue()));
            }
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    public Object maskValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> converted = new LinkedHashMap<>();
            map.forEach((k, v) -> converted.put(String.valueOf(k), v));
            return maskMap(converted);
        }
        if (value instanceof Collection<?> collection) {
            List<Object> maskedList = new ArrayList<>(collection.size());
            for (Object item : collection) {
                maskedList.add(maskValue(item));
            }
            return maskedList;
        }
        return value;
    }

    private boolean isSensitiveKey(String key) {
        if (key == null) {
            return false;
        }
        String normalized = key.replace("_", "").replace("-", "").toLowerCase(Locale.ROOT);
        if (SENSITIVE_KEYS.contains(normalized)) {
            return true;
        }
        return normalized.contains("password")
                || normalized.contains("secret")
                || normalized.contains("token");
    }
}
