package com.cibermax.ecommerce.shared.integration.factiliza.exception;

public class FactilizaException extends RuntimeException {

    public FactilizaException(String message) {
        super(message);
    }

    public FactilizaException(String message, Throwable cause) {
        super(message, cause);
    }
}
