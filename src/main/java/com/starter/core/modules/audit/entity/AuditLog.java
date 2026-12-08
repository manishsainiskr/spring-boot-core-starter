package com.starter.core.modules.audit.entity;

import java.time.Instant;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Document(collection = "audit_logs")
public class AuditLog {

    @Id private String id;
    private String actorId;
    private String actorEmail;
    private String action;
    private String resourceType;
    private String resourceId;
    private String correlationId;
    private String tenantId;
    private String ipAddress;
    private String status;
    private Map<String, Object> details;
    private Instant timestamp = Instant.now();
}
