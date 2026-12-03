package com.cibermax.ecommerce.modules.auth.exception;

public class InvalidRefreshTokenException extends RuntimeException {
    public InvalidRefreshTokenException() {
        super("La sesión de renovación no es válida");
    }
}
