package com.cibermax.ecommerce.modules.empleado.dto.response;

import com.cibermax.ecommerce.modules.empleado.enums.TipoDocumento;
import com.cibermax.ecommerce.modules.usuario.enums.Rol;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

public record EmpleadoResponse(
        UUID id,
        UUID usuarioId,
        String email,
        String nombres,
        String apellidos,
        TipoDocumento tipoDocumento,
        String numeroDocumento,
        LocalDate fechaNacimiento,
        Integer edad,
        String celularPrincipal,
        String celularSecundario,
        String fotoPerfil,
        Boolean active,
        Set<Rol> roles,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
