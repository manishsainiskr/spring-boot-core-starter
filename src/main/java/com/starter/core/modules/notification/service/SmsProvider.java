package com.starter.core.modules.notification.service;

public interface SmsProvider {
    void sendSms(String phoneNumber, String message);
}
