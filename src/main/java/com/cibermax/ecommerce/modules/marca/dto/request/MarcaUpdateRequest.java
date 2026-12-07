package com.cibermax.ecommerce.modules.marca.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Datos para actualizar una marca")
public record MarcaUpdateRequest(
        @Schema(
                description = "Nuevo nombre comercial de la marca",
                example = "Logitech G",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotBlank(message = "El nombre de la marca es obligatorio")
        @Size(max = 100, message = "El nombre de la marca no puede superar los 100 caracteres")
        String nombre
) {
}
