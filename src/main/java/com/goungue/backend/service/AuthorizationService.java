package com.goungue.backend.service;

import com.goungue.backend.config.JwtService;
import com.goungue.backend.exception.ForbiddenException;
import com.goungue.backend.exception.UnauthorizedException;
import com.goungue.backend.model.Utilisateur;
import com.goungue.backend.repository.AdminRepository;
import com.goungue.backend.repository.UtilisateurRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

// Point d'entrée unique pour résoudre "qui appelle, et a-t-il le droit ?" à partir de
// la requête HTTP courante (header Authorization ou cookie de session, via
// TokenExtractor — jamais un header pré-extrait par le contrôleur, pour que ça
// fonctionne aussi bien avec le frontend web en cookie qu'avec un futur client API
// en Bearer token). Remplace les 7 copies de verifierEstAdmin et les 5
// réimplémentations inline de check de rôle qui existaient avant dans les contrôleurs,
// dont aucune ne gérait un token malformé proprement (500 non catché faute de
// try/catch autour de JwtService.extraireEmail) et dont une seule sur huit
// reconnaissait à la fois un admin de la table Admin et un Utilisateur.role="admin".
@Service
@RequiredArgsConstructor
public class AuthorizationService {

    private final JwtService jwtService;
    private final AdminRepository adminRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final TokenExtractor tokenExtractor;

    private String extraireEmail(HttpServletRequest request) {
        String token = tokenExtractor.extraireToken(request);
        if (token == null) {
            throw new UnauthorizedException("Non authentifié");
        }
        try {
            return jwtService.extraireEmail(token);
        } catch (RuntimeException e) {
            throw new UnauthorizedException("Non authentifié");
        }
    }

    /**
     * Le compte Utilisateur correspondant au token, s'il existe. Vide si le token est
     * absent/invalide, ou si le principal est un admin de la table Admin sans ligne
     * Utilisateur correspondante (cas volontairement non-levant : certains appelants,
     * ex. suppression d'un compte, ont besoin de distinguer "pas de compte Utilisateur"
     * de "pas authentifié").
     */
    public Optional<Utilisateur> trouverUtilisateur(HttpServletRequest request) {
        String token = tokenExtractor.extraireToken(request);
        if (token == null) {
            return Optional.empty();
        }
        String email;
        try {
            email = jwtService.extraireEmail(token);
        } catch (RuntimeException e) {
            return Optional.empty();
        }
        return utilisateurRepository.findByEmail(email);
    }

    /** Comme trouverUtilisateur, mais lève 401 si aucun compte Utilisateur ne correspond au token. */
    public Utilisateur requireUtilisateur(HttpServletRequest request) {
        return trouverUtilisateur(request)
                .orElseThrow(() -> new UnauthorizedException("Non authentifié"));
    }

    /** true si le token correspond à un admin (table Admin, ou Utilisateur.role == "admin"). Ne lève jamais. */
    public boolean estAdmin(HttpServletRequest request) {
        try {
            String email = extraireEmail(request);
            if (adminRepository.findByEmail(email).isPresent()) {
                return true;
            }
            return utilisateurRepository.findByEmail(email)
                    .map(u -> "admin".equals(u.getRole()))
                    .orElse(false);
        } catch (UnauthorizedException e) {
            return false;
        }
    }

    /** Lève 401 si non authentifié, 403 si authentifié mais pas admin. */
    public void requireAdmin(HttpServletRequest request) {
        String email = extraireEmail(request);

        if (adminRepository.findByEmail(email).isPresent()) {
            return;
        }

        Utilisateur appelant = utilisateurRepository.findByEmail(email).orElse(null);
        if (appelant == null) {
            throw new UnauthorizedException("Non authentifié");
        }
        if (!"admin".equals(appelant.getRole())) {
            throw new ForbiddenException("Accès réservé aux administrateurs");
        }
    }
}
