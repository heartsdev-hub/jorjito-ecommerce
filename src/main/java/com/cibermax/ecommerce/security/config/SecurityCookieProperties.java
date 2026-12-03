package com.cibermax.ecommerce.security.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

@ConfigurationProperties(prefix = "security.cookie")
public record SecurityCookieProperties(
        String accessTokenName,
        String refreshTokenName,
        boolean secure,
        String sameSite,
        String refreshSameSite,
        String refreshPath
) {

    public SecurityCookieProperties {
        accessTokenName = StringUtils.hasText(accessTokenName) ? accessTokenName : "ACCESS_TOKEN";
        refreshTokenName = StringUtils.hasText(refreshTokenName) ? refreshTokenName : "REFRESH_TOKEN";
        sameSite = StringUtils.hasText(sameSite) ? sameSite : "Lax";
        refreshSameSite = StringUtils.hasText(refreshSameSite) ? refreshSameSite : "Strict";
        refreshPath = StringUtils.hasText(refreshPath) ? refreshPath : "/auth";
    }
}
