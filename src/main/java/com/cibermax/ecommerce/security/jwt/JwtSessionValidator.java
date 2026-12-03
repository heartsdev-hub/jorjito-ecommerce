package com.cibermax.ecommerce.security.jwt;

import com.cibermax.ecommerce.modules.auth.repository.AuthSessionRepository;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.UUID;

@Component
public class JwtSessionValidator implements OAuth2TokenValidator<Jwt> {

    private final AuthSessionRepository repository;
    private final Clock clock;

    public JwtSessionValidator(AuthSessionRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        if (!"access".equals(token.getClaimAsString("typ"))) {
            return failure("El tipo de token no es válido");
        }
        try {
            UUID sessionId = UUID.fromString(token.getClaimAsString("sid"));
            boolean valid = repository
                    .findFirstBySessionIdAndRevokedAtIsNullAndExpiresAtAfterOrderByCreatedAtDesc(sessionId, clock.instant())
                    .map(session -> Boolean.TRUE.equals(session.getUsuario().getActive()))
                    .orElse(false);
            return valid ? OAuth2TokenValidatorResult.success() : failure("La sesión no está activa");
        } catch (RuntimeException exception) {
            return failure("La sesión JWT no es válida");
        }
    }

    private OAuth2TokenValidatorResult failure(String message) {
        return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", message, null));
    }
}
