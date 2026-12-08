package com.starter.core.modules.notification.entity;

import com.starter.core.infrastructure.mongodb.BaseDocument;
import com.starter.core.modules.notification.enums.NotificationChannel;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Document(collection = "notifications")
public class Notification extends BaseDocument {

    private String userId;
    private String tenantId;
    private String title;
    private String message;
    private NotificationChannel channel = NotificationChannel.IN_APP;
    private String actionUrl;
    private boolean read = false;
    private Instant readAt;
}
