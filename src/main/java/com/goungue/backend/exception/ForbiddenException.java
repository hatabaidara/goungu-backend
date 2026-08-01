package com.goungue.backend.exception;

// Token valide, principal identifié, mais rôle insuffisant. Mappée en 403 par GlobalExceptionHandler.
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
