package com.goungue.backend.exception;

// Absence ou invalidité du token (pas de header, token malformé/expiré, ou email
// du token ne correspondant à aucun compte connu). Mappée en 401 par GlobalExceptionHandler.
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) {
        super(message);
    }
}
