# MongoDB & Migrations

- **BaseDocument**: Provides `id`, `createdAt`, `updatedAt`, `createdBy`, `updatedBy`, and `@Version` optimistic locking.
- **SoftDeletable**: Marks `deleted`, `deletedAt`, and `deletedBy` instead of physical deletion on `User` and `ExampleItem`.
- **MongoMigrationRunner**: Applies versioned, idempotent index migrations (`V001_core_indexes`) into `migration_history` (`auto-index-creation` is disabled by default).
