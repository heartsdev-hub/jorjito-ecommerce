package com.cibermax.ecommerce.shared.integration.factiliza.dto;

public record FactilizaResponse(
        Integer status,
        Boolean success,
        String message,
        FactilizaDocumentData data
) {
}
