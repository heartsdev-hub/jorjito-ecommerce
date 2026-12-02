package com.cibermax.ecommerce.shared.integration.factiliza.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "factiliza.api")
public record FactilizaProperties(
        String baseUrl,
        String token,
        Duration connectTimeout,
        Duration readTimeout
) {

    public FactilizaProperties {
        baseUrl = baseUrl == null || baseUrl.isBlank()
                ? "https://api.factiliza.com/v1"
                : baseUrl;
        connectTimeout = connectTimeout == null ? Duration.ofSeconds(5) : connectTimeout;
        readTimeout = readTimeout == null ? Duration.ofSeconds(10) : readTimeout;
    }
}
