package com.starter.core.infrastructure.http;

import com.starter.core.common.exception.ExternalServiceException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import java.net.URI;
import java.util.function.Supplier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class ResilientExternalHttpClient {

    private final RestClient externalRestClient;
    private final SsrfGuard ssrfGuard;
    private final CircuitBreaker circuitBreaker;
    private final Retry retry;

    public ResilientExternalHttpClient(
            RestClient externalRestClient,
            SsrfGuard ssrfGuard,
            CircuitBreakerRegistry circuitBreakerRegistry,
            RetryRegistry retryRegistry) {
        this.externalRestClient = externalRestClient;
        this.ssrfGuard = ssrfGuard;
        this.circuitBreaker = circuitBreakerRegistry.circuitBreaker("externalHttp");
        this.retry = retryRegistry.retry("externalHttp");
    }

    public <T> T get(String url, Class<T> responseType) {
        URI safeUri = ssrfGuard.validateOutboundUri(url);
        Supplier<T> call =
                () -> externalRestClient.get().uri(safeUri).retrieve().body(responseType);
        Supplier<T> decorated =
                Retry.decorateSupplier(
                        retry, CircuitBreaker.decorateSupplier(circuitBreaker, call));
        try {
            return decorated.get();
        } catch (Exception ex) {
            throw new ExternalServiceException("External HTTP GET request failed.", ex);
        }
    }
}
