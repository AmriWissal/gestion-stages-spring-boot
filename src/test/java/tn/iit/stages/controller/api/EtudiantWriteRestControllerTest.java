package tn.iit.stages.controller.api;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.iit.stages.dto.request.AvancementRequest;
import tn.iit.stages.dto.request.DemandeReunionRequest;
import tn.iit.stages.dto.request.LivrableRequest;
import tn.iit.stages.dto.response.AvancementDTO;
import tn.iit.stages.dto.response.LivrableDTO;
import tn.iit.stages.dto.response.ReunionDTO;
import tn.iit.stages.dto.response.StageDTO;
import tn.iit.stages.dto.response.StageDetailDTO;
import tn.iit.stages.exception.AccesRefuseException;
import tn.iit.stages.exception.ApiExceptionHandler;
import tn.iit.stages.exception.Regle;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.model.enums.OrigineReunion;
import tn.iit.stages.model.enums.StatutReunion;
import tn.iit.stages.model.enums.StatutStage;
import tn.iit.stages.security.SecurityConfig;
import tn.iit.stages.service.AvancementService;
import tn.iit.stages.service.EtudiantService;
import tn.iit.stages.service.LivrableService;
import tn.iit.stages.service.StageService;
import tn.iit.stages.service.SuiviService;

@WebMvcTest
@ContextConfiguration(classes = {
        SecurityConfig.class,
        ApiExceptionHandler.class,
        EtudiantRestController.class
})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class EtudiantWriteRestControllerTest {

    private static final String EMAIL = "yessine.benameur@iit.tn";
    private static final String VALID_LIVRABLE_JSON = """
            {
              "titre": "Rapport intermédiaire",
              "url": "https://drive.google.com/file/d/exemple/view",
              "description": "Version 1",
              "etapeId": 10
            }
            """;
    private static final String VALID_AVANCEMENT_JSON = """
            {
              "pourcentage": 60,
              "commentaire": "API REST et tests MockMvc terminés.",
              "difficultes": "Aucune difficulté majeure."
            }
            """;
    private static final String VALID_DEMANDE_REUNION_JSON = """
            {
              "objet": "Point d'avancement UML",
              "ordreDuJour": "Validation du diagramme de séquence",
              "creneauSouhaite": "2027-03-25T14:00:00"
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

    private ReunionDTO reunionDemandeeExemple(Long id) {
        return new ReunionDTO(
                id,
                1L,
                "Yessine Ben Ameur",
                "Point d'avancement UML",
                "Validation du diagramme de séquence",
                OrigineReunion.ETUDIANT,
                StatutReunion.DEMANDEE,
                LocalDateTime.of(2027, 3, 20, 10, 15),
                LocalDateTime.of(2027, 3, 25, 14, 0),
                null,
                30,
                null,
                null,
                null,
                null);
    }

    private LivrableDTO livrableExemple(Long id, String titre) {
        return new LivrableDTO(
                id,
                titre,
                "https://drive.google.com/file/d/exemple/view",
                "Version 1",
                LocalDateTime.of(2027, 3, 12, 10, 0),
                10L,
                0,
                List.of());
    }

    private AvancementDTO avancementExemple(Long id) {
        return new AvancementDTO(
                id,
                60,
                "API REST et tests MockMvc terminés.",
                "Aucune difficulté majeure.",
                LocalDateTime.of(2027, 3, 18, 11, 15));
    }

    private StageDetailDTO detailAvecLivrables(List<LivrableDTO> livrables) {
        StageDTO stage = new StageDTO(
                1L, "Portail", "Desc", LocalDate.of(2027, 2, 1), LocalDate.of(2027, 6, 1),
                StatutStage.EN_COURS, 50, "Yessine Ben Ameur", "IIT-2026-042", EMAIL,
                "Alpha", "Karim", "Sami Ben Ali", "sami.benali@iit.tn");
        return new StageDetailDTO(stage, List.of(), List.of(), List.of(), livrables);
    }

    // ------------------------------------------------------------------ GET /livrables

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void getLivrablesRetourne200EtListe() throws Exception {
        when(stageService.consulterPourEtudiant(EMAIL))
                .thenReturn(detailAvecLivrables(List.of(livrableExemple(3L, "Rapport intermédiaire"))));

        mvc.perform(get("/api/etudiant/livrables"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(3))
                .andExpect(jsonPath("$[0].titre").value("Rapport intermédiaire"));

        verify(stageService).consulterPourEtudiant(EMAIL);
    }

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void getLivrablesVideRetourne200TableauVide() throws Exception {
        when(stageService.consulterPourEtudiant(EMAIL)).thenReturn(detailAvecLivrables(List.of()));

        mvc.perform(get("/api/etudiant/livrables"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void getLivrablesSansStageRetourne404ProblemDetail() throws Exception {
        when(stageService.consulterPourEtudiant(EMAIL))
                .thenThrow(new RessourceIntrouvableException("Aucun stage n'est actuellement associé à votre compte."));

        mvc.perform(get("/api/etudiant/livrables"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));
    }

    // ------------------------------------------------------------------ POST /livrables

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void postLivrableValideRetourne201AvecLocation() throws Exception {
        when(livrableService.ajouter(any(LivrableRequest.class), eq(EMAIL)))
                .thenReturn(livrableExemple(3L, "Rapport intermédiaire"));

        mvc.perform(post("/api/etudiant/livrables")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_LIVRABLE_JSON))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/etudiant/livrables/3")))
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.titre").value("Rapport intermédiaire"))
                .andExpect(jsonPath("$.etapeId").value(10));

        verify(livrableService).ajouter(any(LivrableRequest.class), eq(EMAIL));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"titre\":\"\",\"url\":\"https://example.com/a\"}",
            "{\"titre\":\"Rapport\",\"url\":\"not-a-url\"}",
            "{\"titre\":\"Rapport\",\"url\":\"javascript:alert(1)\"}",
            "{\"titre\":\"Rapport\",\"url\":\"ftp://server/file.pdf\"}"
    })
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void postLivrableInvalideRetourne400SansAppelerService(String json) throws Exception {
        mvc.perform(post("/api/etudiant/livrables")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors").isMap());

        verifyNoInteractions(livrableService);
    }

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void postLivrableSansCsrfRetourne403ProblemDetail() throws Exception {
        mvc.perform(post("/api/etudiant/livrables")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_LIVRABLE_JSON))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403));

        verifyNoInteractions(livrableService);
    }

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void postLivrableEtapeIntrouvableRetourne404ProblemDetail() throws Exception {
        when(livrableService.ajouter(any(LivrableRequest.class), eq(EMAIL)))
                .thenThrow(new RessourceIntrouvableException("Cette étape n'appartient pas à votre stage."));

        mvc.perform(post("/api/etudiant/livrables")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_LIVRABLE_JSON))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));
    }

    // ------------------------------------------------------------------ PUT /livrables/{id}

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void putLivrableValideRetourne200() throws Exception {
        when(livrableService.modifier(eq(3L), any(LivrableRequest.class), eq(EMAIL)))
                .thenReturn(livrableExemple(3L, "Rapport v2"));

        mvc.perform(put("/api/etudiant/livrables/3")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_LIVRABLE_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.titre").value("Rapport v2"));

        verify(livrableService).modifier(eq(3L), any(LivrableRequest.class), eq(EMAIL));
    }

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void putLivrableInvalideRetourne400() throws Exception {
        mvc.perform(put("/api/etudiant/livrables/3")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titre\":\" \",\"url\":\"javascript:void(0)\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.titre").isNotEmpty())
                .andExpect(jsonPath("$.errors.url").isNotEmpty());

        verifyNoInteractions(livrableService);
    }

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void putLivrableAutreEtudiantRetourne403EtIntrouvableRetourne404() throws Exception {
        when(livrableService.modifier(eq(99L), any(LivrableRequest.class), eq(EMAIL)))
                .thenThrow(new AccesRefuseException("Ce stage n'est pas le vôtre."));
        when(livrableService.modifier(eq(404L), any(LivrableRequest.class), eq(EMAIL)))
                .thenThrow(new RessourceIntrouvableException("Livrable introuvable."));

        mvc.perform(put("/api/etudiant/livrables/99")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_LIVRABLE_JSON))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403));

        mvc.perform(put("/api/etudiant/livrables/404")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_LIVRABLE_JSON))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void putLivrableSansCsrfRetourne403() throws Exception {
        mvc.perform(put("/api/etudiant/livrables/3")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_LIVRABLE_JSON))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(livrableService);
    }

    // ------------------------------------------------------------------ DELETE /livrables/{id}

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void deleteLivrableValideRetourne204SansCorps() throws Exception {
        doNothing().when(livrableService).supprimer(3L, EMAIL);

        mvc.perform(delete("/api/etudiant/livrables/3").with(csrf()))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(livrableService).supprimer(3L, EMAIL);
    }

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void deleteLivrableAutreEtudiantRetourne403EtIntrouvableRetourne404() throws Exception {
        doThrow(new AccesRefuseException("Ce stage n'est pas le vôtre."))
                .when(livrableService).supprimer(99L, EMAIL);
        doThrow(new RessourceIntrouvableException("Livrable introuvable."))
                .when(livrableService).supprimer(404L, EMAIL);

        mvc.perform(delete("/api/etudiant/livrables/99").with(csrf()))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403));

        mvc.perform(delete("/api/etudiant/livrables/404").with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void deleteLivrableSansCsrfRetourne403() throws Exception {
        mvc.perform(delete("/api/etudiant/livrables/3"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(livrableService);
    }

    // ------------------------------------------------------------------ POST /livrables/{livrableId}/avancements

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void postAvancementValideRetourne201AvecLocation() throws Exception {
        when(avancementService.declarer(eq(3L), any(AvancementRequest.class), eq(EMAIL)))
                .thenReturn(avancementExemple(15L));

        mvc.perform(post("/api/etudiant/livrables/3/avancements")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_AVANCEMENT_JSON))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/etudiant/livrables/3/avancements/15")))
                .andExpect(jsonPath("$.id").value(15))
                .andExpect(jsonPath("$.pourcentage").value(60))
                .andExpect(jsonPath("$.commentaire").value("API REST et tests MockMvc terminés."));

        verify(avancementService).declarer(eq(3L), any(AvancementRequest.class), eq(EMAIL));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"pourcentage\":150,\"commentaire\":\"Avancement\"}",
            "{\"pourcentage\":-1,\"commentaire\":\"Avancement\"}",
            "{\"pourcentage\":50,\"commentaire\":\"\"}"
    })
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void postAvancementInvalideRetourne400SansAppelerService(String json) throws Exception {
        mvc.perform(post("/api/etudiant/livrables/3/avancements")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors").isMap());

        verifyNoInteractions(avancementService);
    }

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void postAvancementJsonMalFormeRetourne400() throws Exception {
        mvc.perform(post("/api/etudiant/livrables/3/avancements")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{pourcentage: invalide"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(avancementService);
    }

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void postAvancementRegleMetierEtIntrouvableEtAutreEtudiant() throws Exception {
        when(avancementService.declarer(eq(3L), any(AvancementRequest.class), eq(EMAIL)))
                .thenThrow(new RegleMetierException(Regle.DONNEE_INVALIDE,
                        "Le pourcentage ne peut pas être inférieur à 70 %."));
        when(avancementService.declarer(eq(404L), any(AvancementRequest.class), eq(EMAIL)))
                .thenThrow(new RessourceIntrouvableException("Livrable introuvable."));
        when(avancementService.declarer(eq(99L), any(AvancementRequest.class), eq(EMAIL)))
                .thenThrow(new AccesRefuseException("Ce stage n'est pas le vôtre."));

        mvc.perform(post("/api/etudiant/livrables/3/avancements")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_AVANCEMENT_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        mvc.perform(post("/api/etudiant/livrables/404/avancements")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_AVANCEMENT_JSON))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));

        mvc.perform(post("/api/etudiant/livrables/99/avancements")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_AVANCEMENT_JSON))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void postAvancementSansCsrfRetourne403() throws Exception {
        mvc.perform(post("/api/etudiant/livrables/3/avancements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_AVANCEMENT_JSON))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(avancementService);
    }

    // ------------------------------------------------------------------ POST /reunions (#48)

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void postReunionValideRetourne201AvecLocationEtStatutDemandee() throws Exception {
        when(suiviService.demanderReunion(any(DemandeReunionRequest.class), eq(EMAIL)))
                .thenReturn(reunionDemandeeExemple(12L));

        mvc.perform(post("/api/etudiant/reunions")
                        .param("etudiantId", "999")
                        .param("stageId", "999")
                        .param("email", "autre@iit.tn")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_DEMANDE_REUNION_JSON))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/etudiant/reunions/12")))
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.statut").value("DEMANDEE"))
                .andExpect(jsonPath("$.objet").value("Point d'avancement UML"));

        verify(suiviService).demanderReunion(any(DemandeReunionRequest.class), eq(EMAIL));
    }

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void postReunionInvalideRetourne400SansAppelerService() throws Exception {
        mvc.perform(post("/api/etudiant/reunions")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"objet\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.objet").isNotEmpty());

        verifyNoInteractions(suiviService);
    }

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void postReunionDejaEnAttenteRetourne409ProblemDetail() throws Exception {
        when(suiviService.demanderReunion(any(DemandeReunionRequest.class), eq(EMAIL)))
                .thenThrow(new RegleMetierException(Regle.DEMANDE_DEJA_EN_ATTENTE,
                        "Une demande de réunion est déjà en attente."));

        mvc.perform(post("/api/etudiant/reunions")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_DEMANDE_REUNION_JSON))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value("Une demande de réunion est déjà en attente."))
                .andExpect(jsonPath("$.instance").value("/api/etudiant/reunions"));
    }

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void postReunionSansStageOuInactifRetourne404Ou400() throws Exception {
        when(suiviService.demanderReunion(any(DemandeReunionRequest.class), eq(EMAIL)))
                .thenThrow(new RessourceIntrouvableException("Aucun stage n'est actuellement associé à votre compte."))
                .thenThrow(new RegleMetierException(Regle.STATUT_INCOMPATIBLE,
                        "Vous n'avez pas de stage en cours."));

        mvc.perform(post("/api/etudiant/reunions")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_DEMANDE_REUNION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));

        mvc.perform(post("/api/etudiant/reunions")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_DEMANDE_REUNION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void postReunionSansCsrfRetourne403() throws Exception {
        mvc.perform(post("/api/etudiant/reunions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_DEMANDE_REUNION_JSON))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(suiviService);
    }

    // ------------------------------------------------------------------ Auth & Roles

    @Test
    void endpointsEcritureNonAuthentifieRetournent401() throws Exception {
        mvc.perform(get("/api/etudiant/livrables"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(post("/api/etudiant/livrables").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_LIVRABLE_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(put("/api/etudiant/livrables/3").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_LIVRABLE_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(delete("/api/etudiant/livrables/3").with(csrf()))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(post("/api/etudiant/livrables/3/avancements").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_AVANCEMENT_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(post("/api/etudiant/reunions").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_DEMANDE_REUNION_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(stageService, livrableService, avancementService, suiviService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "ENSEIGNANT"})
    void endpointsEcritureAutresRolesRetournent403(String role) throws Exception {
        var user = org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
                .user("autre@iit.tn").roles(role);

        mvc.perform(get("/api/etudiant/livrables").with(user))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(post("/api/etudiant/livrables").with(user).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_LIVRABLE_JSON))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(put("/api/etudiant/livrables/3").with(user).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_LIVRABLE_JSON))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(delete("/api/etudiant/livrables/3").with(user).with(csrf()))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(post("/api/etudiant/livrables/3/avancements").with(user).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_AVANCEMENT_JSON))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(post("/api/etudiant/reunions").with(user).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_DEMANDE_REUNION_JSON))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(stageService, livrableService, avancementService, suiviService);
    }
}
