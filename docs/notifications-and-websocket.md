# Notifications & WebSocket

- `NotificationService`: Supports `IN_APP` (MongoDB), `EMAIL`, and optional `SmsProvider` / `PushNotificationProvider` contracts, plus `validateActionUrl` (rejects `javascript:`/`data:` schemes).
- `WebSocketConfig` & `StompJwtChannelInterceptor` (`app.features.websocket=true`): Exposes `/ws` with explicit origin allowlist and authenticates STOMP `CONNECT` frames via `Authorization: Bearer <jwt>` (never query parameters).
