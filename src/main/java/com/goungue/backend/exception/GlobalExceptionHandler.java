package com.goungue.backend.exception;

import io.jsonwebtoken.JwtException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<String> gererNonAuthentifie(UnauthorizedException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<String> gererAccesRefuse(ForbiddenException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(e.getMessage());
    }

    // Filet de sécurité : tout parsing JWT restant hors AuthorizationService (token
    // malformé, signature invalide...) ne doit jamais remonter en 500 non géré.
    @ExceptionHandler(JwtException.class)
    public ResponseEntity<String> gererTokenInvalide(JwtException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Non authentifié");
    }
}
