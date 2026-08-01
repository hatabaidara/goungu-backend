package com.goungue.backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

// Construit le cookie httpOnly qui porte le JWT de session, à la place du token
// exposé en JS via localStorage côté frontend. secure=false par défaut (dev local en
// HTTP) ; à passer à true en production (COOKIE_SECURE=true, déploiement en HTTPS).
@Component
public class SessionCookieService {

    public static final String COOKIE_NAME = "goungue_session";
    private static final Duration DUREE = Duration.ofHours(24); // doit rester alignée avec JwtService.EXPIRATION_MS

    @Value("${app.cookie-secure:false}")
    private boolean cookieSecure;

    public ResponseCookie construireCookie(String token) {
        return ResponseCookie.from(COOKIE_NAME, token)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Lax")
                .path("/")
                .maxAge(DUREE)
                .build();
    }

    public ResponseCookie construireCookieExpire() {
        return ResponseCookie.from(COOKIE_NAME, "")
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Lax")
                .path("/")
                .maxAge(Duration.ZERO)
                .build();
    }
}
