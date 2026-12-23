package tn.iit.stages.controller.api;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.iit.stages.dto.response.EtudiantProfilResponse;
import tn.iit.stages.exception.ApiExceptionHandler;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.model.enums.Role;
import tn.iit.stages.security.SecurityConfig;
import tn.iit.stages.service.EtudiantService;

@WebMvcTest
@ContextConfiguration(classes = {
        SecurityConfig.class,
        ApiExceptionHandler.class,
        EtudiantRestController.class
})
class EtudiantRestControllerTest {

    private static final String EMAIL = "yessine.benameur@iit.tn";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private EtudiantService etudiantService;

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
}
