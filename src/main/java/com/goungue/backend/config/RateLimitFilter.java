package com.goungue.backend.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

// Limite le nombre de tentatives par IP sur les routes sensibles au bruteforce/à
// l'énumération (login, mot de passe oublié, création d'admin). Fenêtre fixe en
// mémoire — suffisant pour une seule instance backend (déploiement actuel),
// pas besoin d'introduire Redis pour ça. L'IP cliente réelle derrière Caddy dépend
// de server.forward-headers-strategy=framework (application.properties).
@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final Set<String> CHEMINS_LIMITES = Set.of(
            "/api/auth/login",
            "/api/utilisateurs/login",
            "/api/utilisateurs/mot-de-passe-oublie",
            "/api/setup/create-admin"
    );

    private static final int LIMITE = 10;
    private static final long FENETRE_MS = 60_000;
    // Garde-fou anti-fuite mémoire : avec beaucoup d'IP distinctes sur la durée de vie
    // du process, la carte grossirait indéfiniment sans jamais rien nettoyer. Rare en
    // pratique sur ces 4 routes précises ; on la vide entièrement si elle grossit trop.
    private static final int TAILLE_MAX_CARTE = 10_000;

    private static class Compteur {
        final AtomicInteger nombre = new AtomicInteger(0);
        volatile long debutFenetre = System.currentTimeMillis();
    }

    private final ConcurrentHashMap<String, Compteur> compteurs = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        if (!CHEMINS_LIMITES.contains(request.getRequestURI())) {
            filterChain.doFilter(request, response);
            return;
        }

        if (compteurs.size() > TAILLE_MAX_CARTE) {
            compteurs.clear();
        }

        String cle = clientIp(request) + ":" + request.getRequestURI();
        Compteur compteur = compteurs.computeIfAbsent(cle, k -> new Compteur());

        long maintenant = System.currentTimeMillis();
        synchronized (compteur) {
            if (maintenant - compteur.debutFenetre > FENETRE_MS) {
                compteur.debutFenetre = maintenant;
                compteur.nombre.set(0);
            }
        }

        if (compteur.nombre.incrementAndGet() > LIMITE) {
            response.setStatus(429);
            response.setHeader("Retry-After", String.valueOf(FENETRE_MS / 1000));
            response.setContentType("text/plain;charset=UTF-8");
            response.getWriter().write("Trop de tentatives, réessayez dans une minute.");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private String clientIp(HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        return ip != null ? ip : "unknown";
    }
}
