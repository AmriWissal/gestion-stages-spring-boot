package tn.iit.stages.controller.api;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.iit.stages.dto.response.EtapeDTO;
import tn.iit.stages.dto.response.EtudiantProfilResponse;
import tn.iit.stages.dto.response.ObservationDTO;
import tn.iit.stages.dto.response.ReunionDTO;
import tn.iit.stages.dto.response.StageDTO;
import tn.iit.stages.dto.response.StageDetailDTO;
import tn.iit.stages.dto.response.StageEtudiantResponse;
import tn.iit.stages.dto.response.StageEtudiantResponse.EncadrantResume;
import tn.iit.stages.dto.response.StageEtudiantResponse.EntrepriseResume;
import tn.iit.stages.exception.ApiExceptionHandler;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.model.enums.OrigineReunion;
import tn.iit.stages.model.enums.Role;
import tn.iit.stages.model.enums.StatutEtape;
import tn.iit.stages.model.enums.StatutReunion;
import tn.iit.stages.model.enums.StatutStage;
import tn.iit.stages.model.enums.TypeObservation;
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
class EtudiantRestControllerTest {

    private static final String EMAIL = "yessine.benameur@iit.tn";
    private static final String MSG_AUCUN_STAGE = "Aucun stage n'est actuellement associé à votre compte.";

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

    private EtudiantProfilResponse profilExemple() {
        return new EtudiantProfilResponse(
                12L,
                "IIT-2026-042",
                "Ben Ameur",
                "Yessine",
                EMAIL,
                "Génie Logiciel",
                "3GL",
                "+216 20 000 000",
                Role.ETUDIANT);
    }

    private StageEtudiantResponse stageExemple(EncadrantResume encadrant) {
        return new StageEtudiantResponse(
                1L,
                "Conception d'un portail de suivi des stages",
                "Application hybride SSR/CSR",
                LocalDate.of(2027, 2, 1),
                LocalDate.of(2027, 6, 1),
                encadrant == null ? StatutStage.EN_ATTENTE_AFFECTATION : StatutStage.EN_COURS,
                50,
                new EntrepriseResume(
                        7L,
                        "Alpha Technologies",
                        "Développement logiciel",
                        "Route de Tunis km 10",
                        "Sfax",
                        "contact@alpha.tn",
                        "Karim Trabelsi"),
                encadrant);
    }

    private EncadrantResume encadrantExemple() {
        return new EncadrantResume(
                9L, "Ben Ali", "Sami", "sami.benali@iit.tn", "Informatique", "Maître Assistant");
    }

    private StageDetailDTO detailExemple(List<EtapeDTO> etapes, List<ReunionDTO> reunions,
            List<ObservationDTO> observations) {
        StageDTO stage = new StageDTO(
                1L, "Portail", "Desc", LocalDate.of(2027, 2, 1), LocalDate.of(2027, 6, 1),
                StatutStage.EN_COURS, 50, "Yessine Ben Ameur", "IIT-2026-042", EMAIL,
                "Alpha Technologies", "Karim Trabelsi", "Sami Ben Ali", "sami.benali@iit.tn");
        return new StageDetailDTO(stage, etapes, reunions, observations, List.of());
    }

    // ------------------------------------------------------------------ #20 : Profil

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void getProfilRetourne200AvecDtoSansMotDePasse() throws Exception {
        when(etudiantService.getProfilByEmail(EMAIL)).thenReturn(profilExemple());

        mvc.perform(get("/api/etudiant/profil"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.matricule").value("IIT-2026-042"))
                .andExpect(jsonPath("$.nom").value("Ben Ameur"))
                .andExpect(jsonPath("$.prenom").value("Yessine"))
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.filiere").value("Génie Logiciel"))
                .andExpect(jsonPath("$.niveau").value("3GL"))
                .andExpect(jsonPath("$.telephone").value("+216 20 000 000"))
                .andExpect(jsonPath("$.role").value("ETUDIANT"))
                .andExpect(jsonPath("$.motDePasse").doesNotExist());

        verify(etudiantService).getProfilByEmail(EMAIL);
    }

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void getProfilIgnoreParametresClientAntiIdor() throws Exception {
        when(etudiantService.getProfilByEmail(EMAIL)).thenReturn(profilExemple());

        mvc.perform(get("/api/etudiant/profil")
                        .param("email", "autre@iit.tn")
                        .param("id", "999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(EMAIL));

        verify(etudiantService).getProfilByEmail(EMAIL);
    }

    @Test
    void getProfilNonAuthentifieRetourne401ProblemDetail() throws Exception {
        mvc.perform(get("/api/etudiant/profil"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.instance").value("/api/etudiant/profil"));

        verifyNoInteractions(etudiantService);
    }

    @Test
    @WithMockUser(username = "admin@iit.tn", roles = "ADMIN")
    void getProfilAdminRetourne403ProblemDetail() throws Exception {
        mvc.perform(get("/api/etudiant/profil"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.instance").value("/api/etudiant/profil"));

        verifyNoInteractions(etudiantService);
    }

    @Test
    @WithMockUser(username = "prof@iit.tn", roles = "ENSEIGNANT")
    void getProfilEnseignantRetourne403ProblemDetail() throws Exception {
        mvc.perform(get("/api/etudiant/profil"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.instance").value("/api/etudiant/profil"));

        verifyNoInteractions(etudiantService);
    }

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void getProfilIntrouvableRetourne404ProblemDetail() throws Exception {
        when(etudiantService.getProfilByEmail(EMAIL))
                .thenThrow(new RessourceIntrouvableException("Étudiant introuvable."));

        mvc.perform(get("/api/etudiant/profil"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Étudiant introuvable."))
                .andExpect(jsonPath("$.instance").value("/api/etudiant/profil"));
    }

    // ------------------------------------------------------------------ #27 : Stage et suivi (lecture)

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void getStageRetourne200AvecEntrepriseEtEncadrantSansMotDePasse() throws Exception {
        when(stageService.consulterStagePourEtudiant(EMAIL))
                .thenReturn(stageExemple(encadrantExemple()));

        mvc.perform(get("/api/etudiant/stage"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.sujet").value("Conception d'un portail de suivi des stages"))
                .andExpect(jsonPath("$.statut").value("EN_COURS"))
                .andExpect(jsonPath("$.tauxAvancement").value(50))
                .andExpect(jsonPath("$.entreprise.raisonSociale").value("Alpha Technologies"))
                .andExpect(jsonPath("$.entreprise.ville").value("Sfax"))
                .andExpect(jsonPath("$.encadrant.email").value("sami.benali@iit.tn"))
                .andExpect(jsonPath("$.encadrant.departement").value("Informatique"))
                .andExpect(content().string(not(containsString("motDePasse"))));

        verify(stageService).consulterStagePourEtudiant(EMAIL);
    }

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void getStageSansEncadrantRetourneEncadrantNull() throws Exception {
        when(stageService.consulterStagePourEtudiant(EMAIL)).thenReturn(stageExemple(null));

        mvc.perform(get("/api/etudiant/stage"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE_AFFECTATION"))
                .andExpect(jsonPath("$.encadrant").doesNotExist());
    }

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void getEtapesRetourne200EtListeOrdonnee() throws Exception {
        List<EtapeDTO> etapes = List.of(
                new EtapeDTO(10L, 1, "Cadrage", "Périmètre", LocalDate.of(2027, 3, 1),
                        StatutEtape.VALIDEE, LocalDateTime.of(2027, 2, 28, 16, 30), null),
                new EtapeDTO(11L, 2, "Réalisation", null, LocalDate.of(2027, 4, 15),
                        StatutEtape.A_FAIRE, null, null));
        when(stageService.consulterPourEtudiant(EMAIL)).thenReturn(detailExemple(etapes, List.of(), List.of()));

        mvc.perform(get("/api/etudiant/stage/etapes"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].ordre").value(1))
                .andExpect(jsonPath("$[0].libelle").value("Cadrage"))
                .andExpect(jsonPath("$[0].statut").value("VALIDEE"))
                .andExpect(jsonPath("$[1].ordre").value(2))
                .andExpect(content().string(not(containsString("motDePasse"))));

        verify(stageService).consulterPourEtudiant(EMAIL);
    }

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void getReunionsRetourne200AvecStatutsPlanifieeDemandeeEtRefuseeAvecMotif() throws Exception {
        List<ReunionDTO> reunions = List.of(
                new ReunionDTO(5L, 1L, "Yessine Ben Ameur", "Point sprint 2", "UML",
                        OrigineReunion.ENSEIGNANT, StatutReunion.PLANIFIEE, null, null,
                        LocalDateTime.of(2027, 3, 15, 10, 30), 30, "Salle B12", null, null, null),
                new ReunionDTO(6L, 1L, "Yessine Ben Ameur", "Aide rapport", null,
                        OrigineReunion.ETUDIANT, StatutReunion.DEMANDEE,
                        LocalDateTime.of(2027, 3, 20, 9, 0),
                        LocalDateTime.of(2027, 3, 25, 14, 0), null, 30, null, null, null, null),
                new ReunionDTO(7L, 1L, "Yessine Ben Ameur", "Revue plan", "Chapitre 1",
                        OrigineReunion.ETUDIANT, StatutReunion.REFUSEE,
                        LocalDateTime.of(2027, 3, 10, 9, 0),
                        LocalDateTime.of(2027, 3, 12, 14, 0), null, 30, null, null,
                        "Indisponible ce jour-là.", null));
        when(stageService.consulterPourEtudiant(EMAIL)).thenReturn(detailExemple(List.of(), reunions, List.of()));

        mvc.perform(get("/api/etudiant/stage/reunions"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].statut").value("PLANIFIEE"))
                .andExpect(jsonPath("$[0].objet").value("Point sprint 2"))
                .andExpect(jsonPath("$[1].statut").value("DEMANDEE"))
                .andExpect(jsonPath("$[2].statut").value("REFUSEE"))
                .andExpect(jsonPath("$[2].motifRefus").value("Indisponible ce jour-là."))
                .andExpect(content().string(not(containsString("motDePasse"))));

        verify(stageService).consulterPourEtudiant(EMAIL);
    }

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void getObservationsRetourne200EtChampsAttendus() throws Exception {
        List<ObservationDTO> observations = List.of(
                new ObservationDTO(8L, TypeObservation.RECOMMANDATION,
                        "Compléter le diagramme de séquence.", "Sami Ben Ali",
                        LocalDateTime.of(2027, 3, 10, 14, 20)));
        when(stageService.consulterPourEtudiant(EMAIL)).thenReturn(detailExemple(List.of(), List.of(), observations));

        mvc.perform(get("/api/etudiant/stage/observations"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("RECOMMANDATION"))
                .andExpect(jsonPath("$[0].contenu").value("Compléter le diagramme de séquence."))
                .andExpect(jsonPath("$[0].auteur").value("Sami Ben Ali"))
                .andExpect(content().string(not(containsString("motDePasse"))));

        verify(stageService).consulterPourEtudiant(EMAIL);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/etudiant/stage/etapes",
            "/api/etudiant/stage/reunions",
            "/api/etudiant/stage/observations"
    })
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void listesVidesRetournent200TableauVide(String path) throws Exception {
        when(stageService.consulterPourEtudiant(EMAIL))
                .thenReturn(detailExemple(List.of(), List.of(), List.of()));

        mvc.perform(get(path))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("[]"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/etudiant/stage",
            "/api/etudiant/stage/etapes",
            "/api/etudiant/stage/reunions",
            "/api/etudiant/stage/observations"
    })
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void endpointsStageSansStageRetournent404ProblemDetail(String path) throws Exception {
        RessourceIntrouvableException ex = new RessourceIntrouvableException(MSG_AUCUN_STAGE);
        when(stageService.consulterStagePourEtudiant(EMAIL)).thenThrow(ex);
        when(stageService.consulterPourEtudiant(EMAIL)).thenThrow(ex);

        mvc.perform(get(path))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value(MSG_AUCUN_STAGE))
                .andExpect(jsonPath("$.instance").value(path));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/etudiant/stage",
            "/api/etudiant/stage/etapes",
            "/api/etudiant/stage/reunions",
            "/api/etudiant/stage/observations"
    })
    void endpointsStageNonAuthentifieRetournent401ProblemDetail(String path) throws Exception {
        mvc.perform(get(path))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.instance").value(path));

        verifyNoInteractions(stageService);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/etudiant/stage",
            "/api/etudiant/stage/etapes",
            "/api/etudiant/stage/reunions",
            "/api/etudiant/stage/observations"
    })
    @WithMockUser(username = "admin@iit.tn", roles = "ADMIN")
    void endpointsStageAdminRetournent403ProblemDetail(String path) throws Exception {
        mvc.perform(get(path))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.instance").value(path));

        verifyNoInteractions(stageService);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/etudiant/stage",
            "/api/etudiant/stage/etapes",
            "/api/etudiant/stage/reunions",
            "/api/etudiant/stage/observations"
    })
    @WithMockUser(username = "prof@iit.tn", roles = "ENSEIGNANT")
    void endpointsStageEnseignantRetournent403ProblemDetail(String path) throws Exception {
        mvc.perform(get(path))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.instance").value(path));

        verifyNoInteractions(stageService);
    }

    @Test
    @WithMockUser(username = EMAIL, roles = "ETUDIANT")
    void endpointsStageIgnorentParametresClientAntiIdor() throws Exception {
        when(stageService.consulterStagePourEtudiant(EMAIL)).thenReturn(stageExemple(encadrantExemple()));
        when(stageService.consulterPourEtudiant(EMAIL))
                .thenReturn(detailExemple(List.of(), List.of(), List.of()));

        mvc.perform(get("/api/etudiant/stage")
                        .param("etudiantId", "999")
                        .param("stageId", "999")
                        .param("email", "autre@iit.tn"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/etudiant/stage/etapes")
                        .param("etudiantId", "999")
                        .param("stageId", "999")
                        .param("email", "autre@iit.tn"))
                .andExpect(status().isOk());

        verify(stageService).consulterStagePourEtudiant(EMAIL);
        verify(stageService).consulterPourEtudiant(EMAIL);
    }
}
