package com.team21.uber.contracts.config;

import feign.RequestInterceptor;
import org.slf4j.MDC;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.UUID;

/**
 * Spec §2.3 — propagates X-Correlation-ID + X-User-Id + X-User-Role on every
 * outbound Feign call. Headers come from MDC (set by CorrelationIdFilter on
 * inbound HTTP requests). Generates a fresh UUID if none present so that
 * service-to-service calls outside an HTTP context still get a trace ID.
 */
@Configuration
public class FeignCorrelationConfig {

    public static final String CORRELATION_HEADER = "X-Correlation-ID";
    public static final String USER_ID_HEADER     = "X-User-Id";
    public static final String USER_ROLE_HEADER   = "X-User-Role";

    @Bean
    public RequestInterceptor correlationIdInterceptor() {
        return template -> {
            String correlationId = MDC.get("correlationId");
            if (correlationId == null) {
                correlationId = UUID.randomUUID().toString();
            }
            template.header(CORRELATION_HEADER, correlationId);

            String userId = MDC.get("userId");
            if (userId != null) template.header(USER_ID_HEADER, userId);

            String userRole = MDC.get("userRole");
            if (userRole != null) template.header(USER_ROLE_HEADER, userRole);
        };
    }
}
