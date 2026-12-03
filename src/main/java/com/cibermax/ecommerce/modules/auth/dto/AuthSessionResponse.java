package com.cibermax.ecommerce.modules.auth.dto;

import com.cibermax.ecommerce.modules.auth.entity.AuthSession;

import java.time.Instant;
import java.util.UUID;

public record AuthSessionResponse(
        UUID sessionId,
        Instant createdAt,
        Instant expiresAt,
        Instant lastUsedAt,
        String ipAddress,
        String userAgent
) {
    public static AuthSessionResponse from(AuthSession session) {
        return new AuthSessionResponse(
                session.getSessionId(), session.getCreatedAt(), session.getExpiresAt(),
                session.getLastUsedAt(), session.getIpAddress(), session.getUserAgent()
        );
    }
}
