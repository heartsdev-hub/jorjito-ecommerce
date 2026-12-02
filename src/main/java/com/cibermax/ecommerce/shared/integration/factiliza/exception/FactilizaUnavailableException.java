package com.cibermax.ecommerce.shared.integration.factiliza.exception;

public class FactilizaUnavailableException extends FactilizaException {

    public FactilizaUnavailableException(Throwable cause) {
        super("El servicio de Factiliza no está disponible temporalmente", cause);
    }
}
