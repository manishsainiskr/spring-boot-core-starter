package com.starter.core.modules.audit.service;

import com.starter.core.common.pagination.PageResponse;
import com.starter.core.modules.audit.entity.AuditLog;
import com.starter.core.modules.audit.repository.AuditLogRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final MongoTemplate mongoTemplate;
    private final SensitiveDataMasker sensitiveDataMasker;

    public AuditLog record(AuditLog entry) {
        if (entry.getDetails() != null) {
            entry.setDetails(sensitiveDataMasker.maskMap(entry.getDetails()));
        }
        return auditLogRepository.save(entry);
    }

    public PageResponse<AuditLog> query(
            String action, String actorId, String resourceType, Pageable pageable) {
        Criteria criteria = new Criteria();
        if (StringUtils.hasText(action)) {
            criteria = criteria.and("action").is(action.trim());
        }
        if (StringUtils.hasText(actorId)) {
            criteria = criteria.and("actorId").is(actorId.trim());
        }
        if (StringUtils.hasText(resourceType)) {
            criteria = criteria.and("resourceType").is(resourceType.trim());
        }

        Query query = Query.query(criteria).with(pageable);
        List<AuditLog> items = mongoTemplate.find(query, AuditLog.class);
        long total = mongoTemplate.count(Query.query(criteria), AuditLog.class);
        return PageResponse.from(new PageImpl<>(items, pageable, total));
    }
}
