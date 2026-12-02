package com.cibermax.ecommerce.shared.integration.factiliza.exception;

public class FactilizaNotConfiguredException extends FactilizaException {

    public FactilizaNotConfiguredException() {
        super("La integración con Factiliza no está configurada");
    }
}
