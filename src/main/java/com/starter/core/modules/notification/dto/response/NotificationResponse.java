package com.starter.core.modules.notification.dto.response;

import com.starter.core.modules.notification.enums.NotificationChannel;
import java.time.Instant;

public record NotificationResponse(
        String id,
        String title,
        String message,
        NotificationChannel channel,
        String actionUrl,
        boolean read,
        Instant readAt,
        Instant createdAt) {}
