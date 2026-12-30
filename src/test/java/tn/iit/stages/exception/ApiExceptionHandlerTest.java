package tn.iit.stages.exception;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import tn.iit.stages.controller.api.ApiErrorStubConfig;
import tn.iit.stages.security.SecurityConfig;

@WebMvcTest
@ContextConfiguration(classes = {
        SecurityConfig.class,
        ApiExceptionHandler.class,
        ApiErrorStubConfig.class
})
@WithMockUser(roles = "ETUDIANT")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ApiExceptionHandlerTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void validationInvalideRetourne400AvecMapErrors() throws Exception {
        mvc.perform(post("/api/etudiant/test-erreurs/validation")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titre\":\"\",\"email\":\"pas-un-email\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://gestion-stages.iit.tn/problems/validation-error"))
                .andExpect(jsonPath("$.title").value("Données invalides"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.instance").value("/api/etudiant/test-erreurs/validation"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.errors.titre", containsString("Le titre est obligatoire.")))
                .andExpect(jsonPath("$.errors.titre",
                        containsString("Le titre doit contenir au moins 3 caractères.")))
                .andExpect(jsonPath("$.errors.email").value("Format d'adresse e-mail invalide."));
    }

    @Test
    void jsonMalFormeRetourne400() throws Exception {
        mvc.perform(post("/api/etudiant/test-erreurs/validation")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{titre: non-valide"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("Le corps de la requête JSON est invalide ou illisible."))
                .andExpect(content().string(not(containsString("JsonParseException"))));
    }

    @Test
    void formatParametreInvalideRetourne400() throws Exception {
        mvc.perform(get("/api/etudiant/test-erreurs/type/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail", containsString("id")))
                .andExpect(content().string(not(containsString("NumberFormatException"))));
    }

    @Test
    void parametreManquantRetourne400() throws Exception {
        mvc.perform(get("/api/etudiant/test-erreurs/param-obligatoire"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail", containsString("filtre")));
    }

    @Test
    void constraintViolationRetourne400() throws Exception {
        mvc.perform(get("/api/etudiant/test-erreurs/contrainte"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.type").value("https://gestion-stages.iit.tn/problems/validation-error"));
    }

    @Test
    void regleMetierRetourne400() throws Exception {
        mvc.perform(get("/api/etudiant/test-erreurs/regle-metier"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.type").value("https://gestion-stages.iit.tn/problems/business-rule"))
                .andExpect(jsonPath("$.detail").value("La date de fin doit être postérieure à la date de début."));
    }

    @Test
    void ressourceIntrouvableRetourne404() throws Exception {
        mvc.perform(get("/api/etudiant/test-erreurs/introuvable"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.type").value("https://gestion-stages.iit.tn/problems/not-found"))
                .andExpect(jsonPath("$.detail").value("Stage introuvable."))
                .andExpect(jsonPath("$.instance").value("/api/etudiant/test-erreurs/introuvable"));
    }

    @Test
    void doublonRetourne409AvecChampEnErreur() throws Exception {
        mvc.perform(get("/api/etudiant/test-erreurs/doublon"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.type").value("https://gestion-stages.iit.tn/problems/conflict"))
                .andExpect(jsonPath("$.errors.email").value("Cette adresse e-mail est déjà utilisée."));
    }

    @Test
    void violationIntegriteRetourne409SansFuiteSql() throws Exception {
        mvc.perform(get("/api/etudiant/test-erreurs/integrite"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value("L'opération viole une contrainte d'intégrité des données."))
                .andExpect(content().string(not(containsString("UK_ETUDIANT_EMAIL"))))
                .andExpect(content().string(not(containsString("SQL"))));
    }

    @Test
    void accesRefuseRetourne403() throws Exception {
        mvc.perform(get("/api/etudiant/test-erreurs/refuse"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.type").value("https://gestion-stages.iit.tn/problems/forbidden"))
                .andExpect(jsonPath("$.detail").value("Vous n'avez pas les droits nécessaires pour accéder à cette ressource."));
    }

    @Test
    void responseStatusExceptionConserveSonCode() throws Exception {
        mvc.perform(get("/api/etudiant/test-erreurs/response-status"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value("Réunion déjà clôturée."));
    }

    @Test
    void erreurInattendueRetourne500SansFuiteTechnique() throws Exception {
        mvc.perform(get("/api/etudiant/test-erreurs/erreur-inattendue"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.type").value("https://gestion-stages.iit.tn/problems/internal-error"))
                .andExpect(jsonPath("$.title").value("Erreur interne"))
                .andExpect(jsonPath("$.detail").value("Une erreur interne est survenue. Veuillez réessayer ultérieurement."))
                .andExpect(content().string(not(containsString("SECRET_INTERNAL_DATABASE_FAILURE"))))
                .andExpect(content().string(not(containsString("RuntimeException"))))
                .andExpect(content().string(not(containsString("Exception"))))
                .andExpect(content().string(not(containsString("at tn.iit."))));
    }
}
