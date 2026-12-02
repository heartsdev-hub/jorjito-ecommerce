package com.cibermax.ecommerce.shared.integration.factiliza.exception;

public class FactilizaUnauthorizedException extends FactilizaException {

    public FactilizaUnauthorizedException() {
        super("Las credenciales de Factiliza no son válidas");
    }
}
