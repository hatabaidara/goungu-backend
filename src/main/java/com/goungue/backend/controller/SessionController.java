package com.goungue.backend.controller;

import com.goungue.backend.service.SessionCookieService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

// Le token de session vit dans un cookie httpOnly : le frontend ne peut plus le
// vider lui-même en JS (ce que faisait auparavant localStorage.removeItem), il faut
// un endpoint dédié qui pose un cookie expiré.
@RestController
@RequestMapping("/api/session")
@RequiredArgsConstructor
public class SessionController {

    private final SessionCookieService sessionCookieService;

    @PostMapping("/logout")
    public ResponseEntity<?> logout() {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, sessionCookieService.construireCookieExpire().toString())
                .body(Map.of("message", "Déconnecté"));
    }
}
