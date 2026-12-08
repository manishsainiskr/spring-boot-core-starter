package com.starter.core.modules.user.repository;

import com.starter.core.modules.user.entity.User;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface UserRepository extends MongoRepository<User, String> {
    Optional<User> findByNormalizedEmailAndDeletedFalse(String normalizedEmail);

    boolean existsByNormalizedEmailAndDeletedFalse(String normalizedEmail);

    Optional<User> findByIdAndDeletedFalse(String id);

    long countByRoleIdsContainingAndDeletedFalse(String roleId);
}
