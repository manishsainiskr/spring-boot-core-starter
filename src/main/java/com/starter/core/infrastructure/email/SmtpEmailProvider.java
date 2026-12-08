package com.starter.core.infrastructure.email;

import com.starter.core.common.exception.ExternalServiceException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.features", name = "email", havingValue = "true")
public class SmtpEmailProvider implements EmailProvider {

    private final JavaMailSender mailSender;

    @Value("${app.email.from:noreply@example.com}")
    private String defaultFrom;

    @Override
    public void send(EmailMessage message) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            helper.setFrom(defaultFrom);
            helper.setTo(message.to());
            helper.setSubject(message.subject());
            if (StringUtils.hasText(message.textBody())) {
                helper.setText(message.textBody(), message.htmlBody());
            } else {
                helper.setText(message.htmlBody(), true);
            }
            mailSender.send(mimeMessage);
        } catch (MessagingException ex) {
            throw new ExternalServiceException("Failed to send email via SMTP.", ex);
        }
    }
}
