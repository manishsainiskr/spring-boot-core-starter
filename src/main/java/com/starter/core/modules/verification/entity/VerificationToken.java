package com.starter.core.modules.verification.entity;

import com.starter.core.infrastructure.mongodb.BaseDocument;
import com.starter.core.modules.verification.enums.VerificationPurpose;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Document(collection = "verifications")
public class VerificationToken extends BaseDocument {

    private String target;
    private VerificationPurpose purpose;
    private String otpHash;
    private Instant expiresAt;
    private Instant consumedAt;
    private Instant invalidatedAt;
    private Instant lastSentAt;
    private Instant resendAvailableAt;
    private int attempts = 0;
    private int maxAttempts = 5;
}
