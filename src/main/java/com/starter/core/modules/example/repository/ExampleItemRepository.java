package com.starter.core.modules.example.repository;

import com.starter.core.modules.example.entity.ExampleItem;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ExampleItemRepository extends MongoRepository<ExampleItem, String> {
    Optional<ExampleItem> findByIdAndDeletedFalse(String id);
}
