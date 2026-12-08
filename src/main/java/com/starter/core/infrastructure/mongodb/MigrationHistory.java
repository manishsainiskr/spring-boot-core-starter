package com.starter.core.infrastructure.mongodb;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "migration_history")
public class MigrationHistory {

    @Id private String id;

    @Indexed(unique = true)
    private String migrationId;

    private String description;
    private Instant appliedAt;
}
