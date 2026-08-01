package com.goungue.backend.service;

import com.goungue.backend.config.JwtService;
import com.goungue.backend.exception.ForbiddenException;
import com.goungue.backend.exception.UnauthorizedException;
import com.goungue.backend.model.Admin;
import com.goungue.backend.model.Utilisateur;
import com.goungue.backend.repository.AdminRepository;
import com.goungue.backend.repository.UtilisateurRepository;
import io.jsonwebtoken.MalformedJwtException;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

// Verrouille le comportement du service qui a remplacé les 7 copies de
// verifierEstAdmin et les 5 réimplémentations inline de check de rôle : reconnaissance
// des deux systèmes d'admin (table Admin + Utilisateur.role), et gestion propre d'un
// token malformé (401, jamais un 500 non catché comme avant l'extraction du service).
@ExtendWith(MockitoExtension.class)
class AuthorizationServiceTest {

    @Mock private JwtService jwtService;
    @Mock private AdminRepository adminRepository;
    @Mock private UtilisateurRepository utilisateurRepository;
    @Mock private TokenExtractor tokenExtractor;
    @Mock private HttpServletRequest request;

    private AuthorizationService authorizationService;

    @BeforeEach
    void setUp() {
        authorizationService = new AuthorizationService(jwtService, adminRepository, utilisateurRepository, tokenExtractor);
    }

    @Test
    void requireAdmin_accepteUnAdminDeLaTableAdmin() {
        when(tokenExtractor.extraireToken(request)).thenReturn("token-valide");
        when(jwtService.extraireEmail("token-valide")).thenReturn("admin@goungue.com");
        when(adminRepository.findByEmail("admin@goungue.com")).thenReturn(Optional.of(new Admin()));

        assertThatCode(() -> authorizationService.requireAdmin(request)).doesNotThrowAnyException();
    }

    @Test
    void requireAdmin_accepteUnUtilisateurDeRoleAdmin() {
        when(tokenExtractor.extraireToken(request)).thenReturn("token-valide");
        when(jwtService.extraireEmail("token-valide")).thenReturn("jeune-devenu-admin@goungue.com");
        when(adminRepository.findByEmail("jeune-devenu-admin@goungue.com")).thenReturn(Optional.empty());
        Utilisateur admin = new Utilisateur();
        admin.setRole("admin");
        when(utilisateurRepository.findByEmail("jeune-devenu-admin@goungue.com")).thenReturn(Optional.of(admin));

        assertThatCode(() -> authorizationService.requireAdmin(request)).doesNotThrowAnyException();
    }

    @Test
    void requireAdmin_leve403SiRoleNonAdmin() {
        when(tokenExtractor.extraireToken(request)).thenReturn("token-valide");
        when(jwtService.extraireEmail("token-valide")).thenReturn("jeune@goungue.com");
        when(adminRepository.findByEmail("jeune@goungue.com")).thenReturn(Optional.empty());
        Utilisateur jeune = new Utilisateur();
        jeune.setRole("jeune");
        when(utilisateurRepository.findByEmail("jeune@goungue.com")).thenReturn(Optional.of(jeune));

        assertThatThrownBy(() -> authorizationService.requireAdmin(request))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void requireAdmin_leve401SiAucunToken() {
        when(tokenExtractor.extraireToken(request)).thenReturn(null);

        assertThatThrownBy(() -> authorizationService.requireAdmin(request))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void requireAdmin_leve401SansExceptionNonGereeSiTokenMalforme() {
        when(tokenExtractor.extraireToken(request)).thenReturn("token-corrompu");
        when(jwtService.extraireEmail("token-corrompu")).thenThrow(new MalformedJwtException("malformé"));

        assertThatThrownBy(() -> authorizationService.requireAdmin(request))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void estAdmin_renvoieFalseSansLeverSiTokenAbsent() {
        when(tokenExtractor.extraireToken(request)).thenReturn(null);

        assertThat(authorizationService.estAdmin(request)).isFalse();
    }

    @Test
    void estAdmin_renvoieFalseSansLeverSiTokenMalforme() {
        when(tokenExtractor.extraireToken(request)).thenReturn("token-corrompu");
        when(jwtService.extraireEmail("token-corrompu")).thenThrow(new MalformedJwtException("malformé"));

        assertThat(authorizationService.estAdmin(request)).isFalse();
    }

    @Test
    void trouverUtilisateur_estVideSiPrincipalEstUnAdminPurSansLigneUtilisateur() {
        when(tokenExtractor.extraireToken(request)).thenReturn("token-valide");
        when(jwtService.extraireEmail("token-valide")).thenReturn("admin@goungue.com");
        when(utilisateurRepository.findByEmail("admin@goungue.com")).thenReturn(Optional.empty());

        assertThat(authorizationService.trouverUtilisateur(request)).isEmpty();
    }

    @Test
    void requireUtilisateur_leve401SiAucunCompteUtilisateur() {
        when(tokenExtractor.extraireToken(request)).thenReturn(null);

        assertThatThrownBy(() -> authorizationService.requireUtilisateur(request))
                .isInstanceOf(UnauthorizedException.class);
    }
}
