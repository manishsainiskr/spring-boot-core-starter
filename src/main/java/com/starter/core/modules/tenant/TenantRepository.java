package com.starter.core.modules.tenant;

import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface TenantRepository extends MongoRepository<Tenant, String> {
    Optional<Tenant> findByCodeAndActiveTrue(String code);

    Optional<Tenant> findByIdAndActiveTrue(String id);
}
