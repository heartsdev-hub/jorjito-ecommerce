package com.cibermax.ecommerce.modules.marca.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(description = "Información de una marca")
public record MarcaResponse(
        @Schema(description = "Identificador único de la marca", accessMode = Schema.AccessMode.READ_ONLY)
        UUID id,
        @Schema(description = "Nombre comercial de la marca", example = "Logitech")
        String nombre,
        @Schema(description = "Fecha y hora de creación", accessMode = Schema.AccessMode.READ_ONLY)
        Instant createdAt,
        @Schema(description = "Fecha y hora de última actualización", accessMode = Schema.AccessMode.READ_ONLY)
        Instant updatedAt
) {
}
