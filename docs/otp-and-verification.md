# OTP & Verification

- **Endpoints**: `POST /api/v1/verification/otp/request` and `POST /api/v1/verification/otp/verify`.
- **Security**: 6-digit `SecureRandom` OTPs hashed with HMAC-SHA256 (`OtpHasher`) using constant-time comparison, resend cooldown (`RateLimitExceededException`), max attempt lockout, and atomic consumption (`MongoVerificationStore.consumeAtomically`) to prevent replay.
- **Anti-Enumeration**: `/request` always returns a generic response and never exposes the raw OTP.
