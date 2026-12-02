package com.cibermax.ecommerce.shared.integration.factiliza.exception;

public class FactilizaRateLimitException extends FactilizaException {

    public FactilizaRateLimitException() {
        super("Se alcanzó el límite de consultas de Factiliza");
    }
}
