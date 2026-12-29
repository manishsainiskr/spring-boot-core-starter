package com.starter.core.modules.health;

import com.starter.core.common.constants.ApiConstants;
import java.time.Instant;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Unwrapped health endpoint compatible with load balancers and both frontend health checks. */
@RestController
@RequestMapping(ApiConstants.ROUTE_HEALTH)
public class HealthController {

    @GetMapping
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of("status", "ok", "timestamp", Instant.now().toString()));
    }
}
