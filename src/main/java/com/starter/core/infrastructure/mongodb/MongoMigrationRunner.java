package com.starter.core.infrastructure.mongodb;

import java.time.Instant;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.PartialIndexFilter;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

/** Versioned MongoDB migration runner for explicit index and schema initialization. */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "app.mongo",
        name = "migrations-enabled",
        havingValue = "true",
        matchIfMissing = true)
public class MongoMigrationRunner implements ApplicationRunner {

    private final MongoTemplate mongoTemplate;

    @Override
    public void run(ApplicationArguments args) {
        applyMigration(
                "V001_core_indexes",
                "Create core user, role, permission, session, and TTL indexes",
                () -> {
                    // Users: unique normalizedEmail for non-deleted users
                    mongoTemplate
                            .indexOps("users")
                            .createIndex(
                                    new Index()
                                            .on("normalizedEmail", Sort.Direction.ASC)
                                            .unique()
                                            .partial(
                                                    PartialIndexFilter.of(
                                                            Criteria.where("deleted").is(false)))
                                            .named("uk_users_normalized_email_active"));

                    mongoTemplate
                            .indexOps("roles")
                            .createIndex(
                                    new Index()
                                            .on("code", Sort.Direction.ASC)
                                            .unique()
                                            .named("uk_roles_code"));

                    mongoTemplate
                            .indexOps("permissions")
                            .createIndex(
                                    new Index()
                                            .on("code", Sort.Direction.ASC)
                                            .unique()
                                            .named("uk_permissions_code"));

                    mongoTemplate
                            .indexOps("auth_sessions")
                            .createIndex(
                                    new Index()
                                            .on("refreshTokenHash", Sort.Direction.ASC)
                                            .unique()
                                            .named("uk_sessions_token_hash"));

                    mongoTemplate
                            .indexOps("auth_sessions")
                            .createIndex(
                                    new Index()
                                            .on("expiresAt", Sort.Direction.ASC)
                                            .expire(0, TimeUnit.SECONDS)
                                            .named("ttl_sessions_expires"));

                    mongoTemplate
                            .indexOps("verifications")
                            .createIndex(
                                    new Index()
                                            .on("expiresAt", Sort.Direction.ASC)
                                            .expire(0, TimeUnit.SECONDS)
                                            .named("ttl_verifications_expires"));

                    mongoTemplate
                            .indexOps("idempotency_records")
                            .createIndex(
                                    new Index()
                                            .on("userId", Sort.Direction.ASC)
                                            .on("operation", Sort.Direction.ASC)
                                            .on("key", Sort.Direction.ASC)
                                            .unique()
                                            .named("uk_idempotency_scope"));

                    mongoTemplate
                            .indexOps("idempotency_records")
                            .createIndex(
                                    new Index()
                                            .on("expiresAt", Sort.Direction.ASC)
                                            .expire(0, TimeUnit.SECONDS)
                                            .named("ttl_idempotency_expires"));
                });
    }

    private void applyMigration(String migrationId, String description, Runnable action) {
        boolean alreadyApplied =
                mongoTemplate.exists(
                        Query.query(Criteria.where("migrationId").is(migrationId)),
                        MigrationHistory.class);
        if (alreadyApplied) {
            return;
        }
        log.info("Applying MongoDB migration {}: {}", migrationId, description);
        action.run();
        mongoTemplate.save(new MigrationHistory(null, migrationId, description, Instant.now()));
    }
}
