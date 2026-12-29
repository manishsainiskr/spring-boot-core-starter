package com.starter.core.infrastructure.http;

import com.starter.core.common.constants.ApiConstants;
import com.starter.core.config.AppProperties;
import java.time.Duration;
import org.slf4j.MDC;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class ExternalHttpClientConfig {

    @Bean
    public RestClient externalRestClient(RestClient.Builder builder, AppProperties appProperties) {
        AppProperties.HttpClient httpCfg = appProperties.getHttpClient();
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(httpCfg.getConnectTimeoutSeconds()));
        factory.setReadTimeout(Duration.ofSeconds(httpCfg.getReadTimeoutSeconds()));

        return builder.requestFactory(factory)
                .requestInterceptor(
                        (request, body, execution) -> {
                            String correlationId = MDC.get(ApiConstants.MDC_CORRELATION_ID);
                            if (correlationId != null && !correlationId.isBlank()) {
                                request.getHeaders()
                                        .set(ApiConstants.HEADER_CORRELATION_ID, correlationId);
                            }
                            return execution.execute(request, body);
                        })
                .build();
    }
}
