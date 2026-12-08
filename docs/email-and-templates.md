# Email & Templates

- `EmailProvider`: `SmtpEmailProvider` when `app.features.email=true`, otherwise `NoOpEmailProvider`.
- `EmailTemplateService`: Renders Thymeleaf templates under `src/main/resources/templates/email/` (`welcome`, `verification`, `otp`, `password-reset`, `password-changed`, `login-alert`, `status-update`).
- `EmailService`: High-level domain methods for each email flow.
