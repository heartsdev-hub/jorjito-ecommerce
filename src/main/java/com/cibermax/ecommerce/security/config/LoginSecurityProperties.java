package com.cibermax.ecommerce.security.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "security.login")
public record LoginSecurityProperties(
        int maxAttempts,
        Duration lockDuration,
        Duration attemptWindow
) {

    public LoginSecurityProperties {
        maxAttempts = maxAttempts < 1 ? 5 : maxAttempts;
        lockDuration = lockDuration == null ? Duration.ofMinutes(15) : lockDuration;
        attemptWindow = attemptWindow == null ? Duration.ofMinutes(15) : attemptWindow;
    }
}
