package com.starter.core.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.starter.core.common.exception.UnauthorizedException;
import com.starter.core.infrastructure.email.EmailService;
import com.starter.core.infrastructure.messaging.IdempotentConsumerSupport;
import com.starter.core.infrastructure.messaging.OutboxEvent;
import com.starter.core.infrastructure.messaging.OutboxEventRepository;
import com.starter.core.infrastructure.messaging.OutboxPublisherJob;
import com.starter.core.infrastructure.messaging.OutboxService;
import com.starter.core.infrastructure.messaging.OutboxStatus;
import com.starter.core.infrastructure.messaging.RabbitMqConfig;
import com.starter.core.infrastructure.ratelimit.RateLimitStore;
import com.starter.core.infrastructure.redis.RedisCacheService;
import com.starter.core.modules.session.service.SessionService;
import com.starter.core.modules.user.entity.User;
import com.starter.core.modules.user.enums.UserStatus;
import com.starter.core.modules.user.repository.UserRepository;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.IndexInfo;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class InfrastructureIntegrationIT {

    @Container static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7.0");

    @Container
    static final GenericContainer<?> REDIS =
            new GenericContainer<>("redis:7.4-alpine").withExposedPorts(6379);

    @Container
    static final RabbitMQContainer RABBITMQ =
            new RabbitMQContainer("rabbitmq:3.13-management-alpine");

    @Container
    static final GenericContainer<?> MAILPIT =
            new GenericContainer<>("axllent/mailpit:latest")
                    .withExposedPorts(1025, 8025)
                    .waitingFor(Wait.forHttp("/api/v1/messages").forPort(8025));

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", MONGO::getReplicaSetUrl);
        registry.add("app.mongo.transactions-enabled", () -> "true");
        registry.add("app.mongo.migrations-enabled", () -> "true");

        registry.add("app.features.redis", () -> "true");
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));

        registry.add("app.features.rabbitmq", () -> "true");
        registry.add("spring.rabbitmq.host", RABBITMQ::getHost);
        registry.add("spring.rabbitmq.port", RABBITMQ::getAmqpPort);
        registry.add("spring.rabbitmq.username", RABBITMQ::getAdminUsername);
        registry.add("spring.rabbitmq.password", RABBITMQ::getAdminPassword);

        registry.add("app.features.email", () -> "true");
        registry.add("spring.mail.host", MAILPIT::getHost);
        registry.add("spring.mail.port", () -> MAILPIT.getMappedPort(1025));

        registry.add(
                "app.security.jwt.hmac-secret",
                () -> "integration-test-64-byte-jwt-hmac-secret-key-for-hs512-signing-1234");
    }

    @Autowired private TestRestTemplate restTemplate;
    @Autowired private MongoTemplate mongoTemplate;
    @Autowired private TransactionTemplate transactionTemplate;
    @Autowired private UserRepository userRepository;
    @Autowired private SessionService sessionService;
    @Autowired private RedisCacheService redisCacheService;
    @Autowired private RateLimitStore rateLimitStore;
    @Autowired private OutboxService outboxService;
    @Autowired private OutboxPublisherJob outboxPublisherJob;
    @Autowired private OutboxEventRepository outboxEventRepository;
    @Autowired private IdempotentConsumerSupport idempotentConsumerSupport;
    @Autowired private EmailService emailService;

    @Test
    void healthEndpointRespondsWhenApplicationBootsWithAllServices() {
        ResponseEntity<Map> response = restTemplate.getForEntity("/api/v1/health", Map.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsEntry("status", "ok");
    }

    @Test
    void mongoUniqueIndexesAndReplicaSetTransactionRollbackWork() {
        List<IndexInfo> userIndexes = mongoTemplate.indexOps("users").getIndexInfo();
        assertThat(userIndexes)
                .extracting(IndexInfo::getName)
                .contains("uk_users_normalized_email_active");

        User u1 = new User();
        u1.setEmail("dup@example.com");
        u1.setNormalizedEmail("dup@example.com");
        u1.setFirstName("Dup");
        u1.setLastName("One");
        u1.setStatus(UserStatus.ACTIVE);
        userRepository.save(u1);

        User duplicate = new User();
        duplicate.setEmail("dup@example.com");
        duplicate.setNormalizedEmail("dup@example.com");
        duplicate.setFirstName("Dup");
        duplicate.setLastName("Two");
        duplicate.setStatus(UserStatus.ACTIVE);
        assertThatThrownBy(() -> userRepository.save(duplicate))
                .isInstanceOf(DuplicateKeyException.class);

        assertThatThrownBy(
                        () ->
                                transactionTemplate.executeWithoutResult(
                                        status -> {
                                            User txUser = new User();
                                            txUser.setEmail("rollback@example.com");
                                            txUser.setNormalizedEmail("rollback@example.com");
                                            txUser.setFirstName("Roll");
                                            txUser.setLastName("Back");
                                            txUser.setStatus(UserStatus.ACTIVE);
                                            userRepository.save(txUser);
                                            throw new IllegalStateException("Force rollback");
                                        }))
                .isInstanceOf(IllegalStateException.class);

        assertThat(userRepository.existsByNormalizedEmailAndDeletedFalse("rollback@example.com"))
                .isFalse();
    }

    @Test
    void refreshTokenRotationIsAtomicUnderConcurrency() throws Exception {
        SessionService.CreatedSession created =
                sessionService.createSession("user-concurrent", "Chrome", "JUnit", "127.0.0.1");
        String rawToken = created.rawRefreshToken();

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);

        Callable<Boolean> attempt =
                () -> {
                    ready.countDown();
                    start.await();
                    try {
                        sessionService.rotateRefreshToken(rawToken, "127.0.0.1");
                        return true;
                    } catch (UnauthorizedException ex) {
                        return false;
                    }
                };

        Future<Boolean> f1 = pool.submit(attempt);
        Future<Boolean> f2 = pool.submit(attempt);
        ready.await();
        start.countDown();

        boolean r1 = f1.get();
        boolean r2 = f2.get();
        pool.shutdown();

        assertThat(r1 ^ r2).isTrue();
    }

    @Test
    void redisRabbitMqAndMailpitIntegrationsWorkLive() {
        redisCacheService.put("it", "greeting", "hello-redis", Duration.ofMinutes(5), false);
        assertThat(redisCacheService.get("it", "greeting", String.class, false))
                .contains("hello-redis");
        redisCacheService.evict("it", "greeting");
        assertThat(redisCacheService.get("it", "greeting", String.class, false)).isEmpty();

        RateLimitStore.RateLimitDecision d1 =
                rateLimitStore.tryConsume("it:rl:key", 1, Duration.ofSeconds(30));
        RateLimitStore.RateLimitDecision d2 =
                rateLimitStore.tryConsume("it:rl:key", 1, Duration.ofSeconds(30));
        assertThat(d1.allowed()).isTrue();
        assertThat(d2.allowed()).isFalse();

        OutboxEvent event =
                outboxService.enqueue(
                        "Order",
                        "ord-1",
                        "order.created",
                        RabbitMqConfig.EVENTS_EXCHANGE,
                        "starter.event.order.created",
                        null,
                        Map.of("orderId", "ord-1"));
        outboxPublisherJob.publishPendingEvents();
        OutboxEvent reloaded = outboxEventRepository.findById(event.getId()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(OutboxStatus.PUBLISHED);
        assertThat(idempotentConsumerSupport.tryClaimEvent(event.getEventId(), "it-group"))
                .isTrue();
        assertThat(idempotentConsumerSupport.tryClaimEvent(event.getEventId(), "it-group"))
                .isFalse();

        emailService.sendOtpEmail("verify@example.com", "123456", 300L);
        String mailpitUrl =
                "http://"
                        + MAILPIT.getHost()
                        + ":"
                        + MAILPIT.getMappedPort(8025)
                        + "/api/v1/messages";
        Map<?, ?> messages = RestClient.create().get().uri(mailpitUrl).retrieve().body(Map.class);
        assertThat(messages).isNotNull();
        assertThat(((Number) messages.get("total")).intValue()).isGreaterThanOrEqualTo(1);
    }
}
