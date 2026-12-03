package com.cibermax.ecommerce.security.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

import java.time.Duration;

@ConfigurationProperties(prefix = "security.jwt")
public record JwtProperties(
        String issuer,
        String audience,
        Duration accessTokenTtl,
        Duration refreshTokenTtl,
        String privateKeyPath,
        String publicKeyPath,
        String keyId,
        boolean allowEphemeralKeys
) {

    public JwtProperties {
        issuer = StringUtils.hasText(issuer) ? issuer : "employee-management";
        audience = StringUtils.hasText(audience) ? audience : "admin-panel";
        accessTokenTtl = accessTokenTtl == null ? Duration.ofMinutes(15) : accessTokenTtl;
        refreshTokenTtl = refreshTokenTtl == null ? Duration.ofDays(7) : refreshTokenTtl;
        keyId = StringUtils.hasText(keyId) ? keyId : "dev-key-1";
        privateKeyPath = privateKeyPath == null ? "" : privateKeyPath.trim();
        publicKeyPath = publicKeyPath == null ? "" : publicKeyPath.trim();
    }
}
