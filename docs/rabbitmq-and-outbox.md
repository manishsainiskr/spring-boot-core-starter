# RabbitMQ & Transactional Outbox

Enabled via `app.features.rabbitmq=true` (`FEATURE_RABBITMQ=true`).
- `OutboxService`: Persists `MessageEnvelope` payloads into `outbox_events` (`PENDING`).
- `OutboxPublisherJob`: Polls pending events, publishes to RabbitMQ (`starter.events`) with publisher confirms, and retries with exponential backoff up to `maxRetries` before marking `FAILED`.
- `RabbitMqConfig`: Declares `starter.events` exchange, `starter.events.queue`, and DLX/DLQ (`starter.events.dlq`).
- `IdempotentConsumerSupport`: Deduplicates at-least-once deliveries using `processed_messages`.
