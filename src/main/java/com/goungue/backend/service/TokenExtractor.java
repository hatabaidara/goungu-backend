package com.goungue.backend.service;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

// Résout le JWT de la requête courante : header Authorization en priorité (clients
// non-navigateur), repli sur le cookie httpOnly de session (frontend web). Logique
// partagée entre JwtAuthFilter (peuple le SecurityContext) et AuthorizationService
// (vérifications de rôle dans les contrôleurs), pour ne jamais la dupliquer.
@Component
public class TokenExtractor {

    public String extraireToken(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }

        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (SessionCookieService.COOKIE_NAME.equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }

        return null;
    }
}
