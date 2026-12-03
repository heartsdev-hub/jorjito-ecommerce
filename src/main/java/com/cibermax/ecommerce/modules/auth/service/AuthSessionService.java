package com.cibermax.ecommerce.modules.auth.service;

import com.cibermax.ecommerce.modules.auth.entity.AuthSession;
import com.cibermax.ecommerce.modules.auth.exception.InvalidRefreshTokenException;
import com.cibermax.ecommerce.modules.auth.repository.AuthSessionRepository;
import com.cibermax.ecommerce.modules.usuario.entity.Usuario;
import com.cibermax.ecommerce.security.config.JwtProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

@Service
public class AuthSessionService {

    private final AuthSessionRepository repository;
    private final JwtProperties jwtProperties;
    private final Clock clock;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthSessionService(
            AuthSessionRepository repository,
            JwtProperties jwtProperties,
            Clock clock
    ) {
        this.repository = repository;
        this.jwtProperties = jwtProperties;
        this.clock = clock;
    }

    @Transactional
    public IssuedRefreshToken create(Usuario user, String ipAddress, String userAgent) {
        String rawToken = generateToken();
        Instant now = clock.instant();
        AuthSession session = new AuthSession();
        session.setUsuario(user);
        session.setSessionId(UUID.randomUUID());
        session.setTokenFamilyId(UUID.randomUUID());
        session.setRefreshTokenHash(hash(rawToken));
        session.setExpiresAt(now.plus(jwtProperties.refreshTokenTtl()));
        session.setIpAddress(truncate(ipAddress, 64));
        session.setUserAgent(truncate(userAgent, 512));
        repository.saveAndFlush(session);
        return new IssuedRefreshToken(session, rawToken);
    }

    @Transactional
    public IssuedRefreshToken rotate(String rawToken, String ipAddress, String userAgent) {
        AuthSession previous = repository.findByRefreshTokenHash(hash(rawToken))
                .orElseThrow(InvalidRefreshTokenException::new);
        Instant now = clock.instant();

        if (previous.getUsedAt() != null) {
            revokeFamily(previous.getTokenFamilyId(), "REFRESH_TOKEN_REUSE_DETECTED");
            throw new InvalidRefreshTokenException();
        }
        if (previous.getRevokedAt() != null || previous.getExpiresAt().isBefore(now)
                || !Boolean.TRUE.equals(previous.getUsuario().getActive())) {
            throw new InvalidRefreshTokenException();
        }

        previous.setUsedAt(now);
        previous.setLastUsedAt(now);
        repository.saveAndFlush(previous);

        String nextToken = generateToken();
        AuthSession next = new AuthSession();
        next.setUsuario(previous.getUsuario());
        next.setSessionId(previous.getSessionId());
        next.setTokenFamilyId(previous.getTokenFamilyId());
        next.setRefreshTokenHash(hash(nextToken));
        next.setExpiresAt(previous.getExpiresAt());
        next.setIpAddress(truncate(ipAddress, 64));
        next.setUserAgent(truncate(userAgent, 512));
        repository.saveAndFlush(next);

        previous.setReplacedBy(next.getId());
        repository.save(previous);
        return new IssuedRefreshToken(next, nextToken);
    }

    @Transactional
    public void revokeSession(UUID sessionId, String reason) {
        Instant now = clock.instant();
        repository.findAllBySessionIdAndRevokedAtIsNull(sessionId).forEach(session -> {
            session.setRevokedAt(now);
            session.setRevocationReason(truncate(reason, 120));
        });
    }

    @Transactional
    public void revokeByRefreshToken(String rawToken, String reason) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        repository.findByRefreshTokenHash(hash(rawToken)).ifPresent(session -> revokeSession(session.getSessionId(), reason));
    }

    @Transactional
    public void revokeAll(UUID userId, String reason) {
        Instant now = clock.instant();
        repository.findAllByUsuarioIdAndRevokedAtIsNull(userId).forEach(session -> {
            session.setRevokedAt(now);
            session.setRevocationReason(truncate(reason, 120));
        });
    }

    @Transactional(readOnly = true)
    public List<AuthSession> activeSessions(UUID userId) {
        Instant now = clock.instant();
        return repository.findAllByUsuarioIdAndRevokedAtIsNull(userId).stream()
                .filter(session -> session.getExpiresAt().isAfter(now))
                .toList();
    }

    @Transactional
    public void revokeFamily(UUID familyId, String reason) {
        Instant now = clock.instant();
        repository.findAll().stream()
                .filter(session -> familyId.equals(session.getTokenFamilyId()) && session.getRevokedAt() == null)
                .forEach(session -> {
                    session.setRevokedAt(now);
                    session.setRevocationReason(truncate(reason, 120));
                });
    }

    private String generateToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String value) {
        try {
            return HexFormatHolder.format(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("No se pudo calcular el hash del refresh token", exception);
        }
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    public record IssuedRefreshToken(AuthSession session, String rawToken) {
    }

    private static final class HexFormatHolder {
        private static String format(byte[] bytes) {
            StringBuilder result = new StringBuilder(bytes.length * 2);
            for (byte value : bytes) {
                result.append(String.format("%02x", value));
            }
            return result.toString();
        }
    }
}
