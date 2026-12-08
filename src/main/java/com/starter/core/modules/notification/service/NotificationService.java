package com.starter.core.modules.notification.service;

import com.starter.core.common.exception.BadRequestException;
import com.starter.core.common.exception.ForbiddenException;
import com.starter.core.common.exception.ResourceNotFoundException;
import com.starter.core.common.pagination.PageResponse;
import com.starter.core.infrastructure.email.EmailMessage;
import com.starter.core.infrastructure.email.EmailProvider;
import com.starter.core.modules.notification.dto.response.NotificationResponse;
import com.starter.core.modules.notification.entity.Notification;
import com.starter.core.modules.notification.enums.NotificationChannel;
import com.starter.core.modules.notification.repository.NotificationRepository;
import java.net.URI;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final MongoTemplate mongoTemplate;
    private final EmailProvider emailProvider;
    private final Optional<SmsProvider> smsProvider;
    private final Optional<PushNotificationProvider> pushNotificationProvider;

    public NotificationResponse sendInApp(
            String userId, String tenantId, String title, String message, String actionUrl) {
        String safeActionUrl = validateActionUrl(actionUrl);
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setTenantId(tenantId);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setChannel(NotificationChannel.IN_APP);
        notification.setActionUrl(safeActionUrl);
        notification.setRead(false);
        return toResponse(notificationRepository.save(notification));
    }

    public void sendEmailNotification(String toEmail, String title, String message) {
        emailProvider.send(new EmailMessage(toEmail, title, "<p>" + message + "</p>", message));
    }

    public void sendSmsNotification(String phoneNumber, String message) {
        smsProvider.ifPresent(provider -> provider.sendSms(phoneNumber, message));
    }

    public void sendPushNotification(
            String userId, String title, String body, Map<String, String> data) {
        pushNotificationProvider.ifPresent(
                provider -> provider.sendPush(userId, title, body, data));
    }

    public PageResponse<NotificationResponse> listForUser(String userId, Pageable pageable) {
        Page<NotificationResponse> page =
                notificationRepository
                        .findByUserIdOrderByCreatedAtDesc(userId, pageable)
                        .map(this::toResponse);
        return PageResponse.from(page);
    }

    public long unreadCount(String userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    public NotificationResponse markAsRead(String id, String userId) {
        Notification notification =
                notificationRepository
                        .findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Notification", id));
        if (!userId.equals(notification.getUserId())) {
            throw new ForbiddenException("Cannot access another user's notification.");
        }
        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(Instant.now());
            notification = notificationRepository.save(notification);
        }
        return toResponse(notification);
    }

    public long markAllAsRead(String userId) {
        Query query = Query.query(Criteria.where("userId").is(userId).and("read").is(false));
        Update update = new Update().set("read", true).set("readAt", Instant.now());
        return mongoTemplate.updateMulti(query, update, Notification.class).getModifiedCount();
    }

    public String validateActionUrl(String actionUrl) {
        if (!StringUtils.hasText(actionUrl)) {
            return null;
        }
        String trimmed = actionUrl.trim();
        if (trimmed.startsWith("/") && !trimmed.startsWith("//")) {
            return trimmed;
        }
        try {
            URI uri = URI.create(trimmed);
            String scheme = uri.getScheme() != null ? uri.getScheme().toLowerCase(Locale.ROOT) : "";
            if ("http".equals(scheme) || "https".equals(scheme)) {
                return trimmed;
            }
        } catch (IllegalArgumentException ignored) {
            // Fall through to exception
        }
        throw new BadRequestException("Invalid notification action URL.");
    }

    private NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(
                n.getId(),
                n.getTitle(),
                n.getMessage(),
                n.getChannel(),
                n.getActionUrl(),
                n.isRead(),
                n.getReadAt(),
                n.getCreatedAt());
    }
}
