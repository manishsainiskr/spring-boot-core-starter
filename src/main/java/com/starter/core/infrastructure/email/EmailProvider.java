package com.starter.core.infrastructure.email;

public interface EmailProvider {
    void send(EmailMessage message);
}
