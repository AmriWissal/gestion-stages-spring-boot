package tn.iit.stages.security;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** Vérifie l'accès sécurisé et la nature purement CSR des fichiers statiques de l'espace étudiant. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EtudiantStaticPageTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void pageEtudiantNonAuthentifieRedirigeVersLogin() throws Exception {
        mvc.perform(get("/etudiant/index.html"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "ENSEIGNANT"})
    void pageEtudiantInterditeAuxAutresRoles(String role) throws Exception {
        mvc.perform(get("/etudiant/index.html")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
                                .user("autre@iit.tn").roles(role)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "yessine.benameur@iit.tn", roles = "ETUDIANT")
    void etudiantAccedeAuFrontCsrSansThymeleaf() throws Exception {
        mvc.perform(get("/etudiant/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("app.js")))
                .andExpect(content().string(not(matchesPattern("(?s).*\\s(xmlns:)?th:[a-zA-Z-]+\\s*=.*"))));

        mvc.perform(get("/etudiant/api.js")).andExpect(status().isOk());
        mvc.perform(get("/etudiant/forms.js")).andExpect(status().isOk());
        mvc.perform(get("/etudiant/app.js")).andExpect(status().isOk());
        mvc.perform(get("/etudiant/styles.css")).andExpect(status().isOk());
    }
}
