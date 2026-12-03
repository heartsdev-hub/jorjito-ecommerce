package com.cibermax.ecommerce.modules.auth.exception;

public class TooManyLoginAttemptsException extends RuntimeException {
    public TooManyLoginAttemptsException() {
        super("Demasiados intentos. Inténtalo nuevamente más tarde");
    }
}
