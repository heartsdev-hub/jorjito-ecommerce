package com.cibermax.ecommerce.modules.auth.repository;

import com.cibermax.ecommerce.modules.auth.entity.AuthSession;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AuthSessionRepository extends JpaRepository<AuthSession, UUID> {

    @EntityGraph(attributePaths = "usuario")
    Optional<AuthSession> findByRefreshTokenHash(String refreshTokenHash);

    @EntityGraph(attributePaths = "usuario")
    Optional<AuthSession> findFirstBySessionIdAndRevokedAtIsNullAndExpiresAtAfterOrderByCreatedAtDesc(
            UUID sessionId,
            Instant now
    );

    List<AuthSession> findAllBySessionIdAndRevokedAtIsNull(UUID sessionId);

    List<AuthSession> findAllByUsuarioIdAndRevokedAtIsNull(UUID usuarioId);
}
