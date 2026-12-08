# File Storage & Security

- `StorageProvider`: `LocalStorageProvider` (default) or `S3StorageProvider` (`app.features.s3-storage=true`).
- `FileSecurityValidator`: Rejects `..`/null-byte traversal, enforces max size and MIME allowlist, blocks executable signatures (`MZ`, `ELF`, `#!`), and checks magic bytes (`PNG`, `JPEG`, `WEBP`, `PDF`).
- `FileStorageService`: Stores files as private (`isPublic=false`) by default and enforces owner/`SUPER_ADMIN` checks on download and delete.
