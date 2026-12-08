package com.starter.core.modules.notification.service;

import java.util.Map;

public interface PushNotificationProvider {
    void sendPush(String userId, String title, String body, Map<String, String> data);
}
