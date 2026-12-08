package com.starter.core.infrastructure.messaging;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.features", name = "rabbitmq", havingValue = "true")
public class OutboxPublisherJob {

    private final OutboxEventRepository outboxEventRepository;
    private final RabbitTemplate rabbitTemplate;

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval-ms:5000}")
    public void publishPendingEvents() {
        Instant now = Instant.now();
        List<OutboxEvent> pending =
                outboxEventRepository.findTop50ByStatusAndNextAttemptAtBeforeOrderByCreatedAtAsc(
                        OutboxStatus.PENDING, now);
        for (OutboxEvent event : pending) {
            try {
                MessageProperties props = new MessageProperties();
                props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
                props.setMessageId(event.getEventId());
                if (event.getCorrelationId() != null) {
                    props.setHeader("X-Correlation-ID", event.getCorrelationId());
                }
                Message message =
                        new Message(event.getPayloadJson().getBytes(StandardCharsets.UTF_8), props);
                rabbitTemplate.send(
                        event.getExchange(),
                        event.getRoutingKey(),
                        message,
                        new CorrelationData(event.getEventId()));
                event.setStatus(OutboxStatus.PUBLISHED);
                event.setPublishedAt(Instant.now());
                event.setLastError(null);
            } catch (Exception ex) {
                int nextRetry = event.getRetryCount() + 1;
                event.setRetryCount(nextRetry);
                event.setLastError(ex.getMessage());
                if (nextRetry >= event.getMaxRetries()) {
                    event.setStatus(OutboxStatus.FAILED);
                    log.error(
                            "Outbox event {} permanently failed after {} attempts",
                            event.getEventId(),
                            nextRetry,
                            ex);
                } else {
                    long backoffSeconds = (long) Math.pow(2, nextRetry) * 5L;
                    event.setNextAttemptAt(Instant.now().plusSeconds(backoffSeconds));
                }
            }
            outboxEventRepository.save(event);
        }
    }
}
