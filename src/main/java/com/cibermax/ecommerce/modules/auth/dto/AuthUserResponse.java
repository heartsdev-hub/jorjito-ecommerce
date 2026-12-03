package com.cibermax.ecommerce.modules.auth.dto;

import com.cibermax.ecommerce.modules.usuario.entity.Usuario;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record AuthUserResponse(
        UUID id,
        String email,
        List<String> roles,
        List<String> permissions,
        LocalDateTime lastLoginAt
) {
    public static AuthUserResponse from(Usuario user) {
        return new AuthUserResponse(
                user.getId(),
                user.getEmail(),
                user.getRoles().stream().map(Enum::name).sorted().toList(),
                user.getRoles().stream().flatMap(role -> role.getPermisos().stream())
                        .map(Enum::name).distinct().sorted().toList(),
                user.getLastLoginAt()
        );
    }
}
