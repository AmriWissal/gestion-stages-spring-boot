package tn.iit.stages.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.stages.model.entity.Administrateur;
import tn.iit.stages.model.entity.Enseignant;
import tn.iit.stages.model.entity.Etudiant;
import tn.iit.stages.model.entity.Utilisateur;
import tn.iit.stages.repository.UtilisateurRepository;

@WebMvcTest
@ContextConfiguration(classes = {
        SecurityConfig.class,
        UtilisateurDetailsService.class,
        SecurityConfigTest.StubControllers.class
})
class SecurityConfigTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private UtilisateurRepository utilisateurRepository;

    private record CsrfState(Cookie cookie, String maskedFormToken) {}

    @TestConfiguration
    static class StubControllers {

        @Controller
        static class StubWebController {
            @GetMapping("/login")
            @ResponseBody
            String login() {
                return "login-page";
            }

            @GetMapping({"/admin", "/admin/test"})
            @ResponseBody
            String admin() {
                return "admin-ok";
            }

            @PostMapping("/admin/test")
            @ResponseBody
            String adminPost() {
                return "admin-post-ok";
            }

            @GetMapping({"/enseignant", "/enseignant/test"})
            @ResponseBody
            String enseignant() {
                return "enseignant-ok";
            }

            @GetMapping("/etudiant/index.html")
            @ResponseBody
            String etudiant() {
                return "etudiant-ok";
            }
        }

        @RestController
        static class StubApiController {
            @GetMapping("/api/etudiant/test")
            String getEtudiant() {
                return "{\"ok\":true}";
            }

            @PostMapping("/api/etudiant/test")
            String postEtudiant() {
                return "{\"created\":true}";
            }
        }
    }

    private <T extends Utilisateur> T creerCompte(T compte, String email, String motDePasse) {
        compte.setNom("Nom");
        compte.setPrenom("Prenom");
        compte.setEmail(email);
        compte.setMotDePasse(passwordEncoder.encode(motDePasse));
        return compte;
    }

    /**
     * Charge le vrai couple (cookie XSRF-TOKEN, jeton XOR masqué) sans recourir à
     * {@code SecurityMockMvcRequestPostProcessors.csrf()} qui remplace en mémoire
     * le {@code CookieCsrfTokenRepository} du {@code CsrfFilter} par un dépôt de session.
     */
    private CsrfState chargerCsrf(String url) throws Exception {
        MvcResult result = mvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(cookie().exists("XSRF-TOKEN"))
                .andExpect(cookie().httpOnly("XSRF-TOKEN", false))
                .andReturn();

        Cookie xsrfCookie = result.getResponse().getCookie("XSRF-TOKEN");
        CsrfToken csrfToken = (CsrfToken) result.getRequest().getAttribute(CsrfToken.class.getName());
        assertThat(xsrfCookie).isNotNull();
        assertThat(csrfToken).isNotNull();
        return new CsrfState(xsrfCookie, csrfToken.getToken());
    }

    @Test
    void pageLoginPubliqueEmetCookieXsrfNonHttpOnly() throws Exception {
        chargerCsrf("/login");
    }

    @ParameterizedTest
    @ValueSource(strings = {"/admin", "/admin/test", "/enseignant", "/enseignant/test", "/etudiant/index.html"})
    void nonAuthentifieSurSsrRedirigeVersLogin(String path) throws Exception {
        mvc.perform(get(path))
                .andExpect(status().isFound())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void nonAuthentifieSurApiRetourne401ProblemDetail() throws Exception {
        mvc.perform(get("/api/etudiant/test"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.title").isNotEmpty())
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.instance").value("/api/etudiant/test"))
                .andExpect(jsonPath("$.type").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    @WithMockUser(roles = "ETUDIANT")
    void etudiantAutoriseSurSonEspaceEtRefuseAilleurs() throws Exception {
        mvc.perform(get("/etudiant/index.html")).andExpect(status().isOk());
        mvc.perform(get("/api/etudiant/test")).andExpect(status().isOk());
        mvc.perform(get("/admin/test")).andExpect(status().isForbidden());
        mvc.perform(get("/enseignant/test")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ENSEIGNANT")
    void enseignantAutoriseSurSonEspaceEtRefuseAilleurs() throws Exception {
        mvc.perform(get("/enseignant/test")).andExpect(status().isOk());
        mvc.perform(get("/admin/test")).andExpect(status().isForbidden());
        mvc.perform(get("/etudiant/index.html")).andExpect(status().isForbidden());
        mvc.perform(get("/api/etudiant/test"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.title").isNotEmpty())
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.instance").value("/api/etudiant/test"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminAutoriseSurSonEspaceEtRefuseAilleurs() throws Exception {
        mvc.perform(get("/admin/test")).andExpect(status().isOk());
        mvc.perform(get("/enseignant/test")).andExpect(status().isForbidden());
        mvc.perform(get("/etudiant/index.html")).andExpect(status().isForbidden());
        mvc.perform(get("/api/etudiant/test"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.title").isNotEmpty())
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.instance").value("/api/etudiant/test"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    @WithMockUser(roles = "ETUDIANT")
    void postApiSansCsrfRetourne403ProblemDetail() throws Exception {
        mvc.perform(post("/api/etudiant/test"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.title").isNotEmpty())
                .andExpect(jsonPath("$.detail").value("Jeton CSRF absent ou invalide."))
                .andExpect(jsonPath("$.instance").value("/api/etudiant/test"));
    }

    @Test
    @WithMockUser(roles = "ETUDIANT")
    void postApiAvecCookieEtHeaderXsrfPasseLaSecurite() throws Exception {
        CsrfState csrfState = chargerCsrf("/api/etudiant/test");

        mvc.perform(post("/api/etudiant/test")
                        .cookie(csrfState.cookie())
                        .header("X-XSRF-TOKEN", csrfState.cookie().getValue()))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ETUDIANT")
    void postApiAvecHeaderXsrfInvalideRetourne403ProblemDetail() throws Exception {
        CsrfState csrfState = chargerCsrf("/api/etudiant/test");

        mvc.perform(post("/api/etudiant/test")
                        .cookie(csrfState.cookie())
                        .header("X-XSRF-TOKEN", "mauvais-jeton"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.detail").value("Jeton CSRF absent ou invalide."));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void postSsrProtegeParCsrfEtCompatibleFormulaireXor() throws Exception {
        mvc.perform(post("/admin/test")).andExpect(status().isForbidden());

        CsrfState csrfState = chargerCsrf("/admin/test");
        mvc.perform(post("/admin/test")
                        .cookie(csrfState.cookie())
                        .param("_csrf", csrfState.maskedFormToken()))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ETUDIANT")
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.AFTER_METHOD)
    void postApiAvecMockMvcCsrfPostProcessorPasseLaSecurite() throws Exception {
        mvc.perform(post("/api/etudiant/test").with(csrf()))
                .andExpect(status().isOk());
    }

    @Test
    void connexionAdminRedirigeVersAdmin() throws Exception {
        Administrateur admin = creerCompte(new Administrateur(), "admin@iit.tn", "Secret123!");
        when(utilisateurRepository.findByEmail("admin@iit.tn")).thenReturn(Optional.of(admin));
        CsrfState csrfState = chargerCsrf("/login");

        mvc.perform(post("/login")
                        .cookie(csrfState.cookie())
                        .param("_csrf", csrfState.maskedFormToken())
                        .param("username", "admin@iit.tn")
                        .param("password", "Secret123!"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/admin"));
    }

    @Test
    void connexionEnseignantRedirigeVersEnseignant() throws Exception {
        Enseignant prof = creerCompte(new Enseignant(), "prof@iit.tn", "Secret123!");
        when(utilisateurRepository.findByEmail("prof@iit.tn")).thenReturn(Optional.of(prof));
        CsrfState csrfState = chargerCsrf("/login");

        mvc.perform(post("/login")
                        .cookie(csrfState.cookie())
                        .param("_csrf", csrfState.maskedFormToken())
                        .param("username", "PROF@IIT.TN")
                        .param("password", "Secret123!"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/enseignant"));
    }

    @Test
    void connexionEtudiantRedirigeVersIndexEtudiant() throws Exception {
        Etudiant etudiant = creerCompte(new Etudiant(), "etu@iit.tn", "Secret123!");
        etudiant.setMatricule("IIT-2026-10");
        when(utilisateurRepository.findByEmail("etu@iit.tn")).thenReturn(Optional.of(etudiant));
        CsrfState csrfState = chargerCsrf("/login");

        mvc.perform(post("/login")
                        .cookie(csrfState.cookie())
                        .param("_csrf", csrfState.maskedFormToken())
                        .param("username", "etu@iit.tn")
                        .param("password", "Secret123!"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/etudiant/index.html"));
    }

    @Test
    void connexionMotDePasseInvalideRedirigeVersLoginError() throws Exception {
        Etudiant etudiant = creerCompte(new Etudiant(), "etu@iit.tn", "Secret123!");
        etudiant.setMatricule("IIT-2026-11");
        when(utilisateurRepository.findByEmail("etu@iit.tn")).thenReturn(Optional.of(etudiant));
        CsrfState csrfState = chargerCsrf("/login");

        mvc.perform(post("/login")
                        .cookie(csrfState.cookie())
                        .param("_csrf", csrfState.maskedFormToken())
                        .param("username", "etu@iit.tn")
                        .param("password", "MauvaisMotDePasse"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void connexionCompteDesactiveRedirigeVersLoginError() throws Exception {
        Etudiant etudiant = creerCompte(new Etudiant(), "inactif@iit.tn", "Secret123!");
        etudiant.setMatricule("IIT-2026-12");
        etudiant.desactiver();
        when(utilisateurRepository.findByEmail("inactif@iit.tn")).thenReturn(Optional.of(etudiant));
        CsrfState csrfState = chargerCsrf("/login");

        mvc.perform(post("/login")
                        .cookie(csrfState.cookie())
                        .param("_csrf", csrfState.maskedFormToken())
                        .param("username", "inactif@iit.tn")
                        .param("password", "Secret123!"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    @WithMockUser(roles = "ETUDIANT")
    void deconnexionRedirigeVersLoginLogoutEtSupprimeSession() throws Exception {
        CsrfState csrfState = chargerCsrf("/etudiant/index.html");

        mvc.perform(post("/logout")
                        .cookie(csrfState.cookie())
                        .param("_csrf", csrfState.maskedFormToken()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/login?logout"))
                .andExpect(cookie().maxAge("JSESSIONID", 0));
    }
}
