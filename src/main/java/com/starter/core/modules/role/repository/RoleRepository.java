package com.starter.core.modules.role.repository;

import com.starter.core.modules.role.entity.Role;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface RoleRepository extends MongoRepository<Role, String> {
    Optional<Role> findByCode(String code);

    List<Role> findByIdInAndActiveTrue(Collection<String> ids);
}
