# Generators & Setup

- `scripts/setup.mjs`: Cross-platform, idempotent project renamer (`--name`, `--group`, `--package`, `--non-interactive`, `--dry-run`) with path-traversal protection.
- `scripts/generate-module.mjs`: Scaffolds a minimal module (`entity`, `repository`, `dto`, `service`, `controller`, `test`).
- `scripts/generate-crud.mjs`: Scaffolds a full soft-deletable, paginated CRUD module with MapStruct mapper, `MongoTemplate` search, and JUnit 5 test.
