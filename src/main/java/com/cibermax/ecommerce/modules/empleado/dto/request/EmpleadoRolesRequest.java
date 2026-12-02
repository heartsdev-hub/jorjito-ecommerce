package com.cibermax.ecommerce.modules.empleado.dto.request;

import com.cibermax.ecommerce.modules.usuario.enums.Rol;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.Set;

public record EmpleadoRolesRequest(
        @NotEmpty(message = "Debe indicar al menos un rol")
        Set<@NotNull(message = "El rol no puede ser nulo") Rol> roles
) {
}
