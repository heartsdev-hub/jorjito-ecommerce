package com.cibermax.ecommerce.modules.empleado.dto.response;

import com.cibermax.ecommerce.modules.empleado.enums.TipoDocumento;

import java.time.LocalDate;

public record DocumentoConsultaResponse(
        TipoDocumento tipoDocumento,
        String numero,
        String nombres,
        String apellidos,
        LocalDate fechaNacimiento,
        boolean verificadoPorFactiliza
) {
}
