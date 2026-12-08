package com.starter.core.infrastructure.email;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnMissingBean(EmailProvider.class)
public class NoOpEmailProvider implements EmailProvider {

    @Override
    public void send(EmailMessage message) {
        log.debug(
                "Email feature disabled; skipping email to={} subject={}",
                message.to(),
                message.subject());
    }
}
