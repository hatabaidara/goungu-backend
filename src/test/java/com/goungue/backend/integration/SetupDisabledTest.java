package com.goungue.backend.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Contexte Spring dédié (propriété différente de SecurityRegressionTest) : vérifie
// que SETUP_ENABLED=false ferme complètement /api/setup/create-admin, comme documenté
// dans DEPLOY.md pour la procédure post-bootstrap en production.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "setup.enabled=false")
class SetupDisabledTest {

    @Autowired private MockMvc mockMvc;

    @Test
    void createAdmin_renvoie404_quandSetupEstDesactive() throws Exception {
        mockMvc.perform(post("/api/setup/create-admin")
                        .param("email", "peu-importe@goungue.com")
                        .param("motDePasse", "motdepasse123")
                        .param("cleSecrete", "peu-importe"))
                .andExpect(status().isNotFound());
    }
}
