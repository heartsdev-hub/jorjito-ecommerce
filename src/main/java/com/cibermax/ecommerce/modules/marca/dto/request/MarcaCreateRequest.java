package com.cibermax.ecommerce.modules.marca.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Datos para registrar una marca")
public record MarcaCreateRequest(
        @Schema(
                description = "Nombre comercial de la marca",
                example = "Logitech",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotBlank(message = "El nombre de la marca es obligatorio")
        @Size(max = 100, message = "El nombre de la marca no puede superar los 100 caracteres")
        String nombre
) {
}
