package com.cibermax.ecommerce.security.jwt;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAuthenticationConverterTest {

    @Test
    void convertsRolesAndPermissionsWithoutDuplicates() {
        Jwt jwt = new Jwt(
                "token",
                Instant.now(),
                Instant.now().plusSeconds(900),
                Map.of("alg", "RS256"),
                Map.of(
                        "sub", "user-id",
                        "roles", List.of("ADMINISTRADOR", "ADMINISTRADOR"),
                        "permissions", List.of("EMPLEADO_LISTAR", "EMPLEADO_LISTAR")
                )
        );

        var authentication = new JwtAuthenticationConverter().convert(jwt);

        assertThat(authentication.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_ADMINISTRADOR", "EMPLEADO_LISTAR");
    }
}
