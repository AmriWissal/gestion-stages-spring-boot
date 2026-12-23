package tn.iit.stages.controller.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tn.iit.stages.dto.request.AvancementRequest;
import tn.iit.stages.dto.request.LivrableRequest;
import tn.iit.stages.dto.response.AvancementDTO;
import tn.iit.stages.dto.response.LivrableDTO;
import tn.iit.stages.dto.response.StageDTO;
import tn.iit.stages.dto.response.StageDetailDTO;
import tn.iit.stages.exception.ApiExceptionHandler;
import tn.iit.stages.exception.Regle;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.model.enums.StatutStage;
import tn.iit.stages.security.SecurityConfig;
import tn.iit.stages.service.AvancementService;
import tn.iit.stages.service.EtudiantService;
import tn.iit.stages.service.LivrableService;
import tn.iit.stages.service.StageService;
import tn.iit.stages.service.SuiviService;

/**
 * Complète la matrice de couverture MockMvc (#38) sans utiliser {@code .with(csrf())},
 * afin de tester le vrai flux SPA {@code XSRF-TOKEN} (cookie) + {@code X-XSRF-TOKEN} (en-tête),
 * les erreurs de type sur variables de chemin, les limites de taille, l'anti-IDOR restant
 * et l'hygiène des erreurs 409 / 500 sur {@link EtudiantRestController}.
 */
@WebMvcTest
@ContextConfiguration(classes = {
        SecurityConfig.class,
        ApiExceptionHandler.class,
        EtudiantRestController.class
})
@WithMockUser(username = "yessine.benameur@iit.tn", roles = "ETUDIANT")
class EtudiantRestGapCoverageTest {

    private static final String EMAIL = "yessine.benameur@iit.tn";
    private static final String VALID_LIVRABLE_JSON = """
            {
              "titre": "Rapport final",
              "url": "https://drive.google.com/file/d/final/view",
              "description": "Version définitive",
              "etapeId": 10
            }
            """;
    private static final String VALID_AVANCEMENT_JSON = """
            {
              "pourcentage": 80,
              "commentaire": "Tests complets terminés.",
              "difficultes": null
            }
            """;
    private static final String VALID_REUNION_JSON = """
            {
              "objet": "Préparation soutenance",
              "ordreDuJour": "Validation slides",
              "creneauSouhaite": "2027-04-10T10:00:00"
            }
            """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private EtudiantService etudiantService;

    @MockitoBean
    private StageService stageService;

    @MockitoBean
    private AvancementService avancementService;

    @MockitoBean
    private LivrableService livrableService;

    @MockitoBean
    private SuiviService suiviService;

    private Cookie fetchXsrfCookie() throws Exception {
        when(stageService.consulterPourEtudiant(EMAIL)).thenReturn(emptyDetail());
        MvcResult result = mvc.perform(get("/api/etudiant/livrables"))
                .andExpect(status().isOk())
                .andExpect(cookie().exists("XSRF-TOKEN"))
                .andExpect(cookie().httpOnly("XSRF-TOKEN", false))
                .andReturn();
        Cookie cookie = result.getResponse().getCookie("XSRF-TOKEN");
        assertThat(cookie).isNotNull();
        return cookie;
    }

    private StageDetailDTO emptyDetail() {
        StageDTO stage = new StageDTO(
                1L, "Portail", "Desc", LocalDate.of(2027, 2, 1), LocalDate.of(2027, 6, 1),
                StatutStage.EN_COURS, 50, "Yessine Ben Ameur", "IIT-2026-042", EMAIL,
                "Alpha", "Karim", "Sami Ben Ali", "sami.benali@iit.tn");
        return new StageDetailDTO(stage, List.of(), List.of(), List.of(), List.of());
    }

    private LivrableDTO livrable(Long id) {
        return new LivrableDTO(
                id, "Rapport final", "https://drive.google.com/file/d/final/view",
                "Version définitive", LocalDateTime.of(2027, 4, 1, 9, 0), 10L, 0, List.of());
    }

    @Nested
    class FluxCsrfSpa {

        @Test
        void postLivrableAvecCookieEtHeaderXsrfRetourne201() throws Exception {
            Cookie xsrf = fetchXsrfCookie();
            when(livrableService.ajouter(any(LivrableRequest.class), eq(EMAIL)))
                    .thenReturn(livrable(42L));

            mvc.perform(post("/api/etudiant/livrables")
                            .cookie(xsrf)
                            .header("X-XSRF-TOKEN", xsrf.getValue())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_LIVRABLE_JSON))
                    .andExpect(status().isCreated())
                    .andExpect(header().string("Location", endsWith("/api/etudiant/livrables/42")))
                    .andExpect(jsonPath("$.id").value(42));
        }

        @Test
        void postReunionAvecHeaderXsrfInvalideRetourne403ProblemDetail() throws Exception {
            Cookie xsrf = fetchXsrfCookie();

            mvc.perform(post("/api/etudiant/reunions")
                            .cookie(xsrf)
                            .header("X-XSRF-TOKEN", "jeton-invalide")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_REUNION_JSON))
                    .andExpect(status().isForbidden())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(403));

            verifyNoInteractions(suiviService);
        }
    }

    @Nested
    class ValidationEtFormats {

        @Test
        void identifiantNonNumeriqueRetourne400() throws Exception {
            Cookie xsrf = fetchXsrfCookie();

            mvc.perform(put("/api/etudiant/livrables/abc")
                            .cookie(xsrf)
                            .header("X-XSRF-TOKEN", xsrf.getValue())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_LIVRABLE_JSON))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(400));

            mvc.perform(delete("/api/etudiant/livrables/abc")
                            .cookie(xsrf)
                            .header("X-XSRF-TOKEN", xsrf.getValue()))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(400));

            mvc.perform(post("/api/etudiant/livrables/abc/avancements")
                            .cookie(xsrf)
                            .header("X-XSRF-TOKEN", xsrf.getValue())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_AVANCEMENT_JSON))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(400));

            verifyNoInteractions(livrableService, avancementService);
        }

        @Test
        void jsonMalFormeSurLivrableEtReunionRetourne400() throws Exception {
            Cookie xsrf = fetchXsrfCookie();

            mvc.perform(post("/api/etudiant/livrables")
                            .cookie(xsrf)
                            .header("X-XSRF-TOKEN", xsrf.getValue())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{titre: invalide"))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(400));

            mvc.perform(post("/api/etudiant/reunions")
                            .cookie(xsrf)
                            .header("X-XSRF-TOKEN", xsrf.getValue())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{objet: invalide"))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(400));

            verifyNoInteractions(livrableService, suiviService);
        }

        @Test
        void champsTropLongsRetournent400AvecErrors() throws Exception {
            Cookie xsrf = fetchXsrfCookie();
            String difficultesTropLongues = "{\"pourcentage\":50,\"commentaire\":\"OK\",\"difficultes\":\""
                    + "x".repeat(4001) + "\"}";
            String reunionTropLongue = "{\"objet\":\"" + "a".repeat(256) + "\",\"ordreDuJour\":\""
                    + "b".repeat(4001) + "\"}";

            mvc.perform(post("/api/etudiant/livrables/3/avancements")
                            .cookie(xsrf)
                            .header("X-XSRF-TOKEN", xsrf.getValue())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(difficultesTropLongues))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.errors.difficultes").isNotEmpty());

            mvc.perform(post("/api/etudiant/reunions")
                            .cookie(xsrf)
                            .header("X-XSRF-TOKEN", xsrf.getValue())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(reunionTropLongue))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.errors.objet").isNotEmpty())
                    .andExpect(jsonPath("$.errors.ordreDuJour").isNotEmpty());

            verifyNoInteractions(avancementService, suiviService);
        }

        @Test
        void postLivrableStageNonActifRetourne400() throws Exception {
            Cookie xsrf = fetchXsrfCookie();
            when(livrableService.ajouter(any(LivrableRequest.class), eq(EMAIL)))
                    .thenThrow(new RegleMetierException(Regle.STATUT_INCOMPATIBLE,
                            "Vous n'avez pas de stage en cours."));

            mvc.perform(post("/api/etudiant/livrables")
                            .cookie(xsrf)
                            .header("X-XSRF-TOKEN", xsrf.getValue())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_LIVRABLE_JSON))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(400));
        }
    }

    @Nested
    class AntiIdorComplet {

        @Test
        void parametresClientForgesSontIgnoresSurToutesLesRoutes() throws Exception {
            Cookie xsrf = fetchXsrfCookie();
            when(livrableService.ajouter(any(LivrableRequest.class), eq(EMAIL))).thenReturn(livrable(5L));
            when(livrableService.modifier(eq(5L), any(LivrableRequest.class), eq(EMAIL)))
                    .thenReturn(livrable(5L));
            doNothing().when(livrableService).supprimer(5L, EMAIL);
            when(avancementService.declarer(eq(5L), any(AvancementRequest.class), eq(EMAIL)))
                    .thenReturn(new AvancementDTO(9L, 80, "Tests complets terminés.", null,
                            LocalDateTime.of(2027, 4, 2, 10, 0)));

            mvc.perform(get("/api/etudiant/stage/reunions")
                            .param("etudiantId", "999").param("stageId", "999").param("email", "autre@iit.tn"))
                    .andExpect(status().isOk());
            mvc.perform(get("/api/etudiant/stage/observations")
                            .param("etudiantId", "999").param("stageId", "999").param("email", "autre@iit.tn"))
                    .andExpect(status().isOk());
            mvc.perform(post("/api/etudiant/livrables")
                            .cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                            .param("etudiantId", "999").param("email", "autre@iit.tn")
                            .contentType(MediaType.APPLICATION_JSON).content(VALID_LIVRABLE_JSON))
                    .andExpect(status().isCreated());
            mvc.perform(put("/api/etudiant/livrables/5")
                            .cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                            .param("etudiantId", "999").param("email", "autre@iit.tn")
                            .contentType(MediaType.APPLICATION_JSON).content(VALID_LIVRABLE_JSON))
                    .andExpect(status().isOk());
            mvc.perform(delete("/api/etudiant/livrables/5")
                            .cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                            .param("etudiantId", "999").param("email", "autre@iit.tn"))
                    .andExpect(status().isNoContent());
            mvc.perform(post("/api/etudiant/livrables/5/avancements")
                            .cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                            .param("etudiantId", "999").param("email", "autre@iit.tn")
                            .contentType(MediaType.APPLICATION_JSON).content(VALID_AVANCEMENT_JSON))
                    .andExpect(status().isCreated());

            verify(livrableService).ajouter(any(LivrableRequest.class), eq(EMAIL));
            verify(livrableService).modifier(eq(5L), any(LivrableRequest.class), eq(EMAIL));
            verify(livrableService).supprimer(5L, EMAIL);
            verify(avancementService).declarer(eq(5L), any(AvancementRequest.class), eq(EMAIL));
        }
    }

    @Nested
    class HygieneErreursGlobales {

        @Test
        void exceptionInattendueRetourne500SansFuiteTechnique() throws Exception {
            when(stageService.consulterStagePourEtudiant(EMAIL))
                    .thenThrow(new RuntimeException("secret-db-password-leak"));

            mvc.perform(get("/api/etudiant/stage"))
                    .andExpect(status().isInternalServerError())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(500))
                    .andExpect(jsonPath("$.title").value("Erreur interne"))
                    .andExpect(content().string(not(containsString("secret-db-password-leak"))))
                    .andExpect(content().string(not(containsString("RuntimeException"))))
                    .andExpect(content().string(not(containsString("at tn.iit."))));
        }

        @Test
        void violationIntegriteRetourne409SansFuiteSql() throws Exception {
            Cookie xsrf = fetchXsrfCookie();
            when(livrableService.ajouter(any(LivrableRequest.class), eq(EMAIL)))
                    .thenThrow(new DataIntegrityViolationException("SQL [insert]; constraint [UK_SECRET]"));

            mvc.perform(post("/api/etudiant/livrables")
                            .cookie(xsrf)
                            .header("X-XSRF-TOKEN", xsrf.getValue())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_LIVRABLE_JSON))
                    .andExpect(status().isConflict())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(409))
                    .andExpect(content().string(not(containsString("UK_SECRET"))))
                    .andExpect(content().string(not(containsString("SQL"))));
        }
    }
}
