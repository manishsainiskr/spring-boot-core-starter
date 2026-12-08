package com.starter.core.infrastructure.email;

import com.starter.core.config.AppProperties;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final EmailProvider emailProvider;
    private final EmailTemplateService templateService;
    private final AppProperties appProperties;

    public void sendWelcomeEmail(String to, String displayName) {
        String html = templateService.render("welcome", Map.of("displayName", displayName));
        emailProvider.send(
                new EmailMessage(
                        to,
                        "Welcome to " + appProperties.getName(),
                        html,
                        "Welcome, " + displayName));
    }

    public void sendOtpEmail(String to, String otpCode, long expiresInSeconds) {
        String html =
                templateService.render(
                        "otp",
                        Map.of(
                                "otpCode",
                                otpCode,
                                "expiresMinutes",
                                Math.max(1L, expiresInSeconds / 60L)));
        emailProvider.send(
                new EmailMessage(
                        to,
                        "Your verification code",
                        html,
                        "Your verification code is: " + otpCode));
    }

    public void sendPasswordResetEmail(String to, String resetCodeOrLink) {
        String html =
                templateService.render("password-reset", Map.of("resetToken", resetCodeOrLink));
        emailProvider.send(
                new EmailMessage(
                        to,
                        "Password reset request",
                        html,
                        "Use this code/link to reset your password: " + resetCodeOrLink));
    }

    public void sendPasswordChangedEmail(String to, String displayName) {
        String html =
                templateService.render("password-changed", Map.of("displayName", displayName));
        emailProvider.send(
                new EmailMessage(
                        to,
                        "Your password was changed",
                        html,
                        "Your password was recently changed."));
    }

    public void sendLoginAlertEmail(String to, String ipAddress, String userAgent) {
        String html =
                templateService.render(
                        "login-alert",
                        Map.of(
                                "ipAddress", ipAddress != null ? ipAddress : "unknown",
                                "userAgent", userAgent != null ? userAgent : "unknown"));
        emailProvider.send(
                new EmailMessage(
                        to,
                        "New sign-in detected",
                        html,
                        "New sign-in detected from IP " + ipAddress));
    }

    public void sendStatusUpdateEmail(String to, String status, String reason) {
        String html =
                templateService.render(
                        "status-update",
                        Map.of("status", status, "reason", reason != null ? reason : ""));
        emailProvider.send(
                new EmailMessage(
                        to,
                        "Account status updated",
                        html,
                        "Your account status is now: " + status));
    }
}
