package com.starter.core.modules.permission.repository;

import com.starter.core.modules.permission.entity.Permission;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface PermissionRepository extends MongoRepository<Permission, String> {
    Optional<Permission> findByCode(String code);

    List<Permission> findByIdInAndActiveTrue(Collection<String> ids);

    List<Permission> findByActiveTrue();
}
