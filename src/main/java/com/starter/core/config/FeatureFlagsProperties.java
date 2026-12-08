package com.starter.core.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.features")
public class FeatureFlagsProperties {

    private boolean registration = true;
    private boolean emailVerification = false;
    private boolean mobileVerification = false;
    private boolean passwordReset = true;
    private boolean redis = false;
    private boolean rabbitmq = false;
    private boolean email = false;
    private boolean sms = false;
    private boolean pushNotifications = false;
    private boolean fileStorage = true;
    private boolean s3Storage = false;
    private boolean websocket = false;
    private boolean notifications = true;
    private boolean auditLogs = true;
    private boolean multiTenancy = false;
    private boolean rateLimiting = true;
    private boolean idempotency = true;
    private boolean scheduling = true;
    private boolean swagger = true;
    private boolean metrics = true;
    private boolean exampleModule = true;
}
