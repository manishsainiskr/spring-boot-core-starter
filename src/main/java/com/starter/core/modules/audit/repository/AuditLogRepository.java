package com.starter.core.modules.audit.repository;

import com.starter.core.modules.audit.entity.AuditLog;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AuditLogRepository extends MongoRepository<AuditLog, String> {}
