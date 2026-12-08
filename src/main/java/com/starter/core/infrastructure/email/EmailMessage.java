package com.starter.core.infrastructure.email;

public record EmailMessage(String to, String subject, String htmlBody, String textBody) {}
