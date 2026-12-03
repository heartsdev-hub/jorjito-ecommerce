package com.cibermax.ecommerce.security.ratelimit;

import com.cibermax.ecommerce.security.config.LoginSecurityProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;

@Service
public class LoginRateLimiter {

    private static final Logger log = LoggerFactory.getLogger(LoginRateLimiter.class);
    private final StringRedisTemplate redis;
    private final LoginSecurityProperties properties;

    public LoginRateLimiter(StringRedisTemplate redis, LoginSecurityProperties properties) {
        this.redis = redis;
        this.properties = properties;
    }

    public boolean isBlocked(String email, String ipAddress) {
        return count(key("account", email)) >= properties.maxAttempts()
                || count(key("ip", ipAddress)) >= properties.maxAttempts();
    }

    public void recordFailure(String email, String ipAddress) {
        increment(key("account", email));
        increment(key("ip", ipAddress));
    }

    public void clear(String email, String ipAddress) {
        try {
            redis.delete(key("account", email));
            redis.delete(key("ip", ipAddress));
        } catch (RuntimeException exception) {
            log.warn("No se pudo limpiar el límite de login", exception);
        }
    }

    private long count(String key) {
        try {
            String value = redis.opsForValue().get(key);
            return value == null ? 0 : Long.parseLong(value);
        } catch (RuntimeException exception) {
            log.warn("No se pudo consultar el límite de login", exception);
            return 0;
        }
    }

    private void increment(String key) {
        try {
            Long current = redis.opsForValue().increment(key);
            if (current != null && current == 1L) {
                redis.expire(key, properties.attemptWindow());
            }
        } catch (RuntimeException exception) {
            log.warn("No se pudo registrar el intento de login", exception);
        }
    }

    private String key(String type, String value) {
        return "security:login:" + type + ":" + sha256(value == null ? "unknown" : value.trim().toLowerCase());
    }

    private String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("No se pudo calcular la clave de rate limit", exception);
        }
    }
}
