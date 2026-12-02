package com.cibermax.ecommerce.shared.integration.factiliza.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record FactilizaDocumentData(
        String numero,
        String nombres,
        @JsonProperty("apellido_paterno") String apellidoPaterno,
        @JsonProperty("apellido_materno") String apellidoMaterno,
        @JsonProperty("fecha_nacimiento") String fechaNacimiento
) {
}
