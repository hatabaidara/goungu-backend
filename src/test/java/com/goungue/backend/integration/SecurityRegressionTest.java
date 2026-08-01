package com.goungue.backend.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.goungue.backend.model.Utilisateur;
import com.goungue.backend.repository.UtilisateurRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Verrouille les régressions ciblées par l'audit et son suivi : le bug de pattern sur
// /api/articles/admin, la whitelist de rôles à l'inscription, le rejet des .svg à
// l'upload, et le rate limiting sur les routes sensibles. Sans ces tests, un futur
// commit pourrait réintroduire silencieusement une faille déjà corrigée.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SecurityRegressionTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UtilisateurRepository utilisateurRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void articlesAdmin_sansAuthentification_estRefuse() throws Exception {
        mockMvc.perform(get("/api/articles/admin"))
                .andExpect(result -> assertThat(result.getResponse().getStatus()).isIn(401, 403));
    }

    @Test
    void programmes_restePublicSansAuthentification() throws Exception {
        mockMvc.perform(get("/api/programmes"))
                .andExpect(status().isOk());
    }

    @Test
    void inscription_roleAdminEstRejete() throws Exception {
        Map<String, String> body = Map.of(
                "email", "tentative-admin@goungue.com",
                "motDePasse", "motdepasse123",
                "prenom", "Test",
                "nom", "Utilisateur",
                "role", "admin"
        );

        mockMvc.perform(post("/api/utilisateurs/inscription")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest());

        assertThat(utilisateurRepository.findByEmail("tentative-admin@goungue.com")).isEmpty();
    }

    @Test
    void inscription_roleJeuneEstAccepteEtPoseUnCookieDeSession() throws Exception {
        Map<String, String> body = Map.of(
                "email", "nouveau-jeune@goungue.com",
                "motDePasse", "motdepasse123",
                "prenom", "Test",
                "nom", "Jeune",
                "role", "jeune"
        );

        MvcResult result = mockMvc.perform(post("/api/utilisateurs/inscription")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn();

        String setCookie = result.getResponse().getHeader("Set-Cookie");
        assertThat(setCookie).contains("goungue_session=").contains("HttpOnly");
    }

    @Test
    void uploadImage_extensionSvgEstRejetee() throws Exception {
        Utilisateur admin = new Utilisateur();
        admin.setEmail("admin-images@goungue.com");
        admin.setMotDePasse(passwordEncoder.encode("motdepasse123"));
        admin.setPrenom("Admin");
        admin.setNom("Images");
        admin.setRole("admin");
        utilisateurRepository.save(admin);

        Map<String, String> loginBody = Map.of("email", "admin-images@goungue.com", "motDePasse", "motdepasse123");
        MvcResult loginResult = mockMvc.perform(post("/api/utilisateurs/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginBody)))
                .andExpect(status().isOk())
                .andReturn();

        Cookie sessionCookie = loginResult.getResponse().getCookie("goungue_session");
        assertThat(sessionCookie).isNotNull();

        MockMultipartFile fichierMalveillant = new MockMultipartFile(
                "fichier", "image.svg", "image/svg+xml",
                "<svg onload=\"alert(1)\"></svg>".getBytes()
        );

        mockMvc.perform(multipart("/api/images")
                        .file(fichierMalveillant)
                        .param("cle", "test-cle")
                        .cookie(sessionCookie))
                .andExpect(status().isBadRequest());
    }

    @Test
    void routesSensibles_declenchentLeRateLimitingApresTropDeTentatives() throws Exception {
        boolean bloqueAuMoinsUneFois = false;
        for (int i = 0; i < 20; i++) {
            MvcResult result = mockMvc.perform(post("/api/setup/create-admin")
                            .param("email", "rate-limit-test@goungue.com")
                            .param("motDePasse", "motdepasse123")
                            .param("cleSecrete", "mauvaise-cle"))
                    .andReturn();
            if (result.getResponse().getStatus() == 429) {
                bloqueAuMoinsUneFois = true;
                break;
            }
        }
        assertThat(bloqueAuMoinsUneFois).isTrue();
    }
}
