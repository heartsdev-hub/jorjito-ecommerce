package com.cibermax.ecommerce.modules.auth.exception;

public class InvalidLoginException extends RuntimeException {
    public InvalidLoginException() {
        super("El correo o la contraseña no son válidos");
    }
}
