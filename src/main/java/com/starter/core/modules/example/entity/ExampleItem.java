package com.starter.core.modules.example.entity;

import com.starter.core.infrastructure.mongodb.BaseDocument;
import com.starter.core.infrastructure.mongodb.SoftDeletable;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Document(collection = "example_items")
public class ExampleItem extends BaseDocument implements SoftDeletable {

    private String name;
    private String description;
    private String category;
    private boolean active = true;
    private boolean deleted = false;
    private Instant deletedAt;
    private String deletedBy;
}
