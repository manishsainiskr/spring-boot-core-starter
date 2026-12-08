package com.starter.core.modules.audit.aspect;

import com.starter.core.config.FeatureFlagsProperties;
import com.starter.core.modules.audit.annotation.Auditable;
import com.starter.core.modules.audit.entity.AuditLog;
import com.starter.core.modules.audit.service.AuditLogService;
import com.starter.core.security.principal.AuthenticatedUser;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.MDC;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Aspect
@Component
@RequiredArgsConstructor
public class AuditableAspect {

    private final AuditLogService auditLogService;
    private final FeatureFlagsProperties featureFlags;

    @Around("@annotation(auditable)")
    public Object aroundAuditable(ProceedingJoinPoint joinPoint, Auditable auditable)
            throws Throwable {
        if (!featureFlags.isAuditLogs()) {
            return joinPoint.proceed();
        }

        String status = "SUCCESS";
        try {
            return joinPoint.proceed();
        } catch (Throwable ex) {
            status = "FAILURE";
            throw ex;
        } finally {
            AuditLog logEntry = buildEntry(joinPoint, auditable, status);
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(
                        new TransactionSynchronization() {
                            @Override
                            public void afterCommit() {
                                auditLogService.record(logEntry);
                            }
                        });
            } else {
                auditLogService.record(logEntry);
            }
        }
    }

    private AuditLog buildEntry(ProceedingJoinPoint joinPoint, Auditable auditable, String status) {
        AuditLog entry = new AuditLog();
        entry.setAction(auditable.action());
        entry.setResourceType(auditable.resourceType());
        entry.setStatus(status);
        entry.setCorrelationId(MDC.get("correlationId"));
        entry.setTimestamp(Instant.now());

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser user) {
            entry.setActorId(user.getUserId());
            entry.setActorEmail(user.getEmail());
            entry.setTenantId(user.getTenantId());
        }

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("method", joinPoint.getSignature().toShortString());
        entry.setDetails(details);
        return entry;
    }
}
