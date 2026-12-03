package com.cibermax.ecommerce.modules.auth.service;

import com.cibermax.ecommerce.modules.auth.dto.AuthSessionResponse;
import com.cibermax.ecommerce.modules.auth.dto.AuthUserResponse;
import com.cibermax.ecommerce.modules.auth.dto.LoginRequest;
import com.cibermax.ecommerce.modules.auth.dto.PasswordChangeRequest;
import com.cibermax.ecommerce.modules.auth.exception.InvalidLoginException;
import com.cibermax.ecommerce.modules.auth.exception.InvalidRefreshTokenException;
import com.cibermax.ecommerce.modules.auth.exception.TooManyLoginAttemptsException;
import com.cibermax.ecommerce.modules.auditoria.enums.SecurityAuditEventType;
import com.cibermax.ecommerce.modules.auditoria.service.SecurityAuditService;
import com.cibermax.ecommerce.modules.usuario.entity.Usuario;
import com.cibermax.ecommerce.modules.usuario.repository.UsuarioRepository;
import com.cibermax.ecommerce.security.jwt.JwtTokenService;
import com.cibermax.ecommerce.security.config.LoginSecurityProperties;
import com.cibermax.ecommerce.security.ratelimit.LoginRateLimiter;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UsuarioRepository usuarioRepository;
    private final AuthSessionService sessionService;
    private final JwtTokenService tokenService;
    private final LoginRateLimiter rateLimiter;
    private final SecurityAuditService auditService;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final LoginSecurityProperties loginProperties;

    public AuthService(
            AuthenticationManager authenticationManager,
            UsuarioRepository usuarioRepository,
            AuthSessionService sessionService,
            JwtTokenService tokenService,
            LoginRateLimiter rateLimiter,
            SecurityAuditService auditService,
            PasswordEncoder passwordEncoder,
            Clock clock,
            LoginSecurityProperties loginProperties
    ) {
        this.authenticationManager = authenticationManager;
        this.usuarioRepository = usuarioRepository;
        this.sessionService = sessionService;
        this.tokenService = tokenService;
        this.rateLimiter = rateLimiter;
        this.auditService = auditService;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.loginProperties = loginProperties;
    }

    @Transactional
    public LoginOutcome login(LoginRequest request, String ipAddress, String userAgent, String correlationId) {
        String email = request.email().trim().toLowerCase();
        if (rateLimiter.isBlocked(email, ipAddress)) {
            auditService.record(SecurityAuditEventType.LOGIN_FAILED, null, ipAddress, userAgent, false,
                    "RATE_LIMITED", correlationId);
            throw new TooManyLoginAttemptsException();
        }

        try {
            Authentication authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(email, request.password())
            );
            Usuario user = (Usuario) authentication.getPrincipal();
            rateLimiter.clear(email, ipAddress);
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);
            user.setLastLoginAt(LocalDateTime.now(clock));
            usuarioRepository.saveAndFlush(user);
            AuthSessionService.IssuedRefreshToken refresh = sessionService.create(user, ipAddress, userAgent);
            String accessToken = tokenService.createAccessToken(user, refresh.session().getSessionId());
            auditService.record(SecurityAuditEventType.LOGIN_SUCCESS, user.getId(), ipAddress, userAgent, true,
                    null, correlationId);
            return new LoginOutcome(accessToken, refresh.rawToken(), AuthUserResponse.from(user));
        } catch (AuthenticationException exception) {
            rateLimiter.recordFailure(email, ipAddress);
            registerFailedAttempt(email, ipAddress, userAgent, correlationId);
            auditService.record(SecurityAuditEventType.LOGIN_FAILED, null, ipAddress, userAgent, false,
                    "INVALID_CREDENTIALS", correlationId);
            throw new InvalidLoginException();
        }
    }

    private void registerFailedAttempt(String email, String ipAddress, String userAgent, String correlationId) {
        usuarioRepository.findByEmailIgnoreCase(email).ifPresent(user -> {
            int attempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(attempts);
            if (attempts >= loginProperties.maxAttempts()) {
                user.setLockedUntil(clock.instant().plus(loginProperties.lockDuration()));
                user.setFailedLoginAttempts(0);
                usuarioRepository.saveAndFlush(user);
                auditService.record(SecurityAuditEventType.ACCOUNT_LOCKED, user.getId(), ipAddress, userAgent, false,
                        "TOO_MANY_ATTEMPTS", correlationId);
            } else {
                usuarioRepository.save(user);
            }
        });
    }

    @Transactional
    public LoginOutcome refresh(String rawToken, String ipAddress, String userAgent, String correlationId) {
        if (!StringUtils.hasText(rawToken)) {
            throw new InvalidRefreshTokenException();
        }
        AuthSessionService.IssuedRefreshToken refresh = sessionService.rotate(rawToken, ipAddress, userAgent);
        Usuario user = refresh.session().getUsuario();
        String accessToken = tokenService.createAccessToken(user, refresh.session().getSessionId());
        auditService.record(SecurityAuditEventType.TOKEN_REFRESHED, user.getId(), ipAddress, userAgent, true,
                null, correlationId);
        return new LoginOutcome(accessToken, refresh.rawToken(), AuthUserResponse.from(user));
    }

    @Transactional
    public void logout(Authentication authentication, String refreshToken, String ipAddress, String userAgent, String correlationId) {
        UUID sessionId = sessionId(authentication);
        if (sessionId != null) {
            sessionService.revokeSession(sessionId, "LOGOUT");
        } else {
            sessionService.revokeByRefreshToken(refreshToken, "LOGOUT");
        }
        auditService.record(SecurityAuditEventType.LOGOUT, userId(authentication), ipAddress, userAgent, true,
                null, correlationId);
    }

    @Transactional
    public void logoutAll(Authentication authentication, String ipAddress, String userAgent, String correlationId) {
        UUID userId = userId(authentication);
        if (userId == null) {
            throw new InvalidRefreshTokenException();
        }
        sessionService.revokeAll(userId, "LOGOUT_ALL");
        auditService.record(SecurityAuditEventType.SESSION_REVOKED, userId, ipAddress, userAgent, true,
                "LOGOUT_ALL", correlationId);
    }

    @Transactional(readOnly = true)
    public AuthUserResponse currentUser(Authentication authentication) {
        UUID userId = userId(authentication);
        if (userId == null) {
            throw new InvalidLoginException();
        }
        return AuthUserResponse.from(usuarioRepository.findById(userId).orElseThrow(InvalidLoginException::new));
    }

    @Transactional(readOnly = true)
    public List<AuthSessionResponse> sessions(Authentication authentication) {
        UUID userId = userId(authentication);
        if (userId == null) {
            throw new InvalidLoginException();
        }
        return sessionService.activeSessions(userId).stream().map(AuthSessionResponse::from).toList();
    }

    @Transactional
    public void revokeSession(Authentication authentication, UUID sessionId, String ipAddress, String userAgent, String correlationId) {
        UUID userId = userId(authentication);
        if (userId == null || sessionService.activeSessions(userId).stream().noneMatch(session -> session.getSessionId().equals(sessionId))) {
            throw new InvalidRefreshTokenException();
        }
        sessionService.revokeSession(sessionId, "USER_REVOKED");
        auditService.record(SecurityAuditEventType.SESSION_REVOKED, userId, ipAddress, userAgent, true,
                "USER_REVOKED", correlationId);
    }

    @Transactional
    public void changePassword(Authentication authentication, PasswordChangeRequest request, String ipAddress, String userAgent, String correlationId) {
        UUID userId = userId(authentication);
        Usuario user = usuarioRepository.findById(userId).orElseThrow(InvalidLoginException::new);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new BadCredentialsException("La contraseña actual no es válida");
        }
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new IllegalArgumentException("Las contraseñas no coinciden");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        usuarioRepository.saveAndFlush(user);
        sessionService.revokeAll(userId, "PASSWORD_CHANGED");
        auditService.record(SecurityAuditEventType.PASSWORD_CHANGED, userId, ipAddress, userAgent, true,
                null, correlationId);
    }

    private UUID userId(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            return null;
        }
        try {
            return UUID.fromString(jwt.getSubject());
        } catch (RuntimeException exception) {
            return null;
        }
    }

    private UUID sessionId(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            return null;
        }
        try {
            return UUID.fromString(jwt.getClaimAsString("sid"));
        } catch (RuntimeException exception) {
            return null;
        }
    }

    public record LoginOutcome(
            String accessToken,
            String refreshToken,
            AuthUserResponse user
    ) {
    }
}
