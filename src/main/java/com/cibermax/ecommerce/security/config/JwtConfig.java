package com.cibermax.ecommerce.security.config;

import com.cibermax.ecommerce.security.jwt.JwtSessionValidator;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.time.Clock;

@Configuration
@EnableConfigurationProperties({JwtProperties.class, SecurityCookieProperties.class, LoginSecurityProperties.class})
public class JwtConfig {

    @Bean
    Clock securityClock() {
        return Clock.systemUTC();
    }

    @Bean
    KeyPair jwtKeyPair(JwtProperties properties) {
        try {
            boolean privateKeyConfigured = hasText(properties.privateKeyPath());
            boolean publicKeyConfigured = hasText(properties.publicKeyPath());

            if (privateKeyConfigured != publicKeyConfigured) {
                throw new IllegalStateException(
                        "JWT_PRIVATE_KEY_PATH y JWT_PUBLIC_KEY_PATH deben configurarse juntos"
                );
            }

            if (privateKeyConfigured
                    && publicKeyConfigured
                    && Files.exists(Path.of(properties.privateKeyPath()))
                    && Files.exists(Path.of(properties.publicKeyPath()))) {
                return new KeyPair(
                        readPublicKey(Path.of(properties.publicKeyPath())),
                        readPrivateKey(Path.of(properties.privateKeyPath()))
                );
            }
            if (!properties.allowEphemeralKeys()) {
                throw new IllegalStateException("No se encontraron las claves RSA JWT configuradas");
            }
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (Exception exception) {
            throw new IllegalStateException("No se pudieron inicializar las claves RSA JWT", exception);
        }
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    @Bean
    JwtEncoder jwtEncoder(KeyPair keyPair, JwtProperties properties) {
        RSAKey rsaKey = new RSAKey.Builder((RSAPublicKey) keyPair.getPublic())
                .privateKey(keyPair.getPrivate())
                .keyID(properties.keyId())
                .build();
        JWKSource<SecurityContext> source = (selector, context) -> selector.select(new JWKSet(rsaKey));
        return new NimbusJwtEncoder(source);
    }

    @Bean
    JwtDecoder jwtDecoder(
            KeyPair keyPair,
            JwtProperties properties,
            JwtSessionValidator sessionValidator
    ) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey((RSAPublicKey) keyPair.getPublic()).build();
        OAuth2TokenValidator<Jwt> issuerValidator = JwtValidators.createDefaultWithIssuer(properties.issuer());
        OAuth2TokenValidator<Jwt> audienceValidator =
                token -> token.getAudience().contains(properties.audience())
                        ? org.springframework.security.oauth2.core.OAuth2TokenValidatorResult.success()
                        : org.springframework.security.oauth2.core.OAuth2TokenValidatorResult.failure(
                        new org.springframework.security.oauth2.core.OAuth2Error("invalid_token", "Audiencia JWT inválida", null));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(issuerValidator, audienceValidator, sessionValidator));
        return decoder;
    }

    private static PrivateKey readPrivateKey(Path path) throws Exception {
        byte[] encoded = decodePem(Files.readString(path, StandardCharsets.UTF_8), "PRIVATE KEY");
        return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(encoded));
    }

    private static PublicKey readPublicKey(Path path) throws Exception {
        byte[] encoded = decodePem(Files.readString(path, StandardCharsets.UTF_8), "PUBLIC KEY");
        return KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(encoded));
    }

    private static byte[] decodePem(String pem, String label) {
        String content = pem
                .replace("-----BEGIN " + label + "-----", "")
                .replace("-----END " + label + "-----", "")
                .replaceAll("\\s", "");
        return Base64.getDecoder().decode(content);
    }
}
