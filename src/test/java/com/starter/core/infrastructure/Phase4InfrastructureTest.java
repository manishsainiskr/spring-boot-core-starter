package com.starter.core.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.starter.core.common.exception.BadRequestException;
import com.starter.core.common.exception.ForbiddenException;
import com.starter.core.config.AppProperties;
import com.starter.core.infrastructure.email.EmailMessage;
import com.starter.core.infrastructure.email.EmailProvider;
import com.starter.core.infrastructure.email.EmailService;
import com.starter.core.infrastructure.email.EmailTemplateService;
import com.starter.core.infrastructure.http.SsrfGuard;
import com.starter.core.infrastructure.messaging.OutboxEvent;
import com.starter.core.infrastructure.messaging.OutboxEventRepository;
import com.starter.core.infrastructure.messaging.OutboxPublisherJob;
import com.starter.core.infrastructure.messaging.OutboxService;
import com.starter.core.infrastructure.messaging.OutboxStatus;
import com.starter.core.infrastructure.redis.RedisCacheKeyBuilder;
import com.starter.core.infrastructure.storage.FileSecurityValidator;
import com.starter.core.infrastructure.storage.LocalStorageProvider;
import com.starter.core.modules.file.entity.FileMetadata;
import com.starter.core.modules.file.repository.FileMetadataRepository;
import com.starter.core.modules.file.service.FileStorageService;
import com.starter.core.security.principal.AuthenticatedUser;
import java.io.ByteArrayInputStream;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

class Phase4InfrastructureTest {

    @Test
    void redisCacheKeyBuilderFormatsTenantAwareKeys() {
        AppProperties props = new AppProperties();
        props.setName("starter-app");
        RedisCacheKeyBuilder builder = new RedisCacheKeyBuilder(props);

        assertThat(builder.buildKey("users", "123")).isEqualTo("starter-app:global:users:123");
        assertThat(builder.buildTenantKey("acme corp", "settings", "theme"))
                .isEqualTo("starter-app:acme_corp:settings:theme");
    }

    @Test
    void fileSecurityValidatorAndLocalStoragePreventTraversalAndEnforceOwnership(
            @TempDir Path tempDir) throws Exception {
        AppProperties props = new AppProperties();
        props.getStorage().setLocalBasePath(tempDir.toString());

        FileSecurityValidator validator = new FileSecurityValidator(props);
        LocalStorageProvider provider = new LocalStorageProvider(props);

        assertThatThrownBy(() -> validator.sanitizeFilename("../../etc/passwd"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> provider.load("../secret.txt"))
                .isInstanceOf(BadRequestException.class);

        byte[] exeBytes = new byte[] {'M', 'Z', 0x00, 0x01};
        assertThatThrownBy(() -> validator.validateFile("image/png", exeBytes.length, exeBytes))
                .isInstanceOf(BadRequestException.class);

        byte[] pngHeader = new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
        assertThatThrownBy(
                        () ->
                                validator.validateFile(
                                        "application/pdf", pngHeader.length, pngHeader))
                .isInstanceOf(BadRequestException.class);

        validator.validateFile("image/png", pngHeader.length, pngHeader);
        provider.store(
                "2026/12/sample.png",
                new ByteArrayInputStream(pngHeader),
                pngHeader.length,
                "image/png");
        try (var loaded = provider.load("2026/12/sample.png")) {
            assertThat(loaded.readAllBytes()).isEqualTo(pngHeader);
        }

        FileMetadataRepository metadataRepo = mock(FileMetadataRepository.class);
        FileStorageService storageService =
                new FileStorageService(provider, validator, metadataRepo);

        FileMetadata privateFile = new FileMetadata();
        privateFile.setId("f1");
        privateFile.setOwnerId("owner-1");
        privateFile.setPublic(false);
        privateFile.setObjectKey("2026/12/sample.png");
        when(metadataRepo.findById("f1")).thenReturn(Optional.of(privateFile));

        AuthenticatedUser otherUser =
                new AuthenticatedUser(
                        "user-2",
                        "u2@example.com",
                        "s2",
                        "User 2",
                        List.of("USER"),
                        List.of(),
                        null);
        assertThatThrownBy(() -> storageService.getMetadata("f1", otherUser))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void outboxServiceAndPublisherHandleSuccessAndBackoffRetry() {
        OutboxEventRepository repo = mock(OutboxEventRepository.class);
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        OutboxService outboxService = new OutboxService(repo, mapper);

        when(repo.save(any(OutboxEvent.class))).thenAnswer(inv -> inv.getArgument(0));
        OutboxEvent event =
                outboxService.enqueue(
                        "User",
                        "u1",
                        "user.created",
                        "starter.events",
                        "starter.event.user.created",
                        "tenant-1",
                        Map.of("userId", "u1"));
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(event.getPayloadJson()).contains("\"eventType\":\"user.created\"");

        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        OutboxPublisherJob job = new OutboxPublisherJob(repo, rabbitTemplate);

        when(repo.findTop50ByStatusAndNextAttemptAtBeforeOrderByCreatedAtAsc(
                        any(OutboxStatus.class), any(Instant.class)))
                .thenReturn(List.of(event));

        doThrow(new RuntimeException("Broker down"))
                .when(rabbitTemplate)
                .send(
                        any(String.class),
                        any(String.class),
                        any(Message.class),
                        any(CorrelationData.class));

        job.publishPendingEvents();
        assertThat(event.getRetryCount()).isEqualTo(1);
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(event.getLastError()).contains("Broker down");
    }

    @Test
    void emailServiceRendersThymeleafOtpTemplate() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode("HTML");
        resolver.setCharacterEncoding("UTF-8");

        SpringTemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);

        AppProperties props = new AppProperties();
        props.setName("CoreStarter");
        EmailTemplateService templateService = new EmailTemplateService(engine, props);
        EmailProvider provider = mock(EmailProvider.class);
        EmailService emailService = new EmailService(provider, templateService, props);

        emailService.sendOtpEmail("user@example.com", "654321", 300L);

        ArgumentCaptor<EmailMessage> captor = ArgumentCaptor.forClass(EmailMessage.class);
        verify(provider).send(captor.capture());
        assertThat(captor.getValue().to()).isEqualTo("user@example.com");
        assertThat(captor.getValue().htmlBody()).contains("654321");
        assertThat(captor.getValue().htmlBody()).contains("CoreStarter");
    }

    @Test
    void ssrfGuardBlocksInternalAndMetadataUrls() {
        SsrfGuard guard = new SsrfGuard();
        assertThatThrownBy(() -> guard.validateOutboundUri("http://127.0.0.1:8080/actuator"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(
                        () -> guard.validateOutboundUri("http://169.254.169.254/latest/meta-data/"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> guard.validateOutboundUri("file:///etc/passwd"))
                .isInstanceOf(BadRequestException.class);
    }
}
