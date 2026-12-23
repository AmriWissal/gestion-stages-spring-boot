package tn.iit.stages.exception;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import tn.iit.stages.controller.web.WebErrorStubConfig;
import tn.iit.stages.security.SecurityConfig;

@WebMvcTest
@ContextConfiguration(classes = {
        SecurityConfig.class,
        GlobalExceptionHandler.class,
        WebErrorStubConfig.class
})
@WithMockUser(roles = "ADMIN")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void ressourceIntrouvableRendVue404AvecStatut404() throws Exception {
        mvc.perform(get("/admin/test-erreurs/introuvable"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"))
                .andExpect(model().attribute("status", 404))
                .andExpect(model().attribute("message", "Dossier étudiant introuvable."))
                .andExpect(content().string(containsString("404")))
                .andExpect(content().string(containsString("Retour à l'accueil")))
                .andExpect(content().string(not(containsString("at tn.iit."))))
                .andExpect(content().string(not(containsString("Exception"))));
    }

    @Test
    void accesRefuseRendVue403AvecStatut403() throws Exception {
        mvc.perform(get("/admin/test-erreurs/refuse"))
                .andExpect(status().isForbidden())
                .andExpect(view().name("error/403"))
                .andExpect(model().attribute("status", 403))
                .andExpect(content().string(containsString("403")))
                .andExpect(content().string(containsString("Accès refusé")))
                .andExpect(content().string(not(containsString("at tn.iit."))))
                .andExpect(content().string(not(containsString("@PreAuthorize"))));
    }

    @Test
    void responseStatus404Et403ConserventLeursVues() throws Exception {
        mvc.perform(get("/admin/test-erreurs/response-status-404"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));

        mvc.perform(get("/admin/test-erreurs/response-status-403"))
                .andExpect(status().isForbidden())
                .andExpect(view().name("error/403"));
    }

    @Test
    void doublonEtRegleMetierConserventLeurCodeHttp() throws Exception {
        mvc.perform(get("/admin/test-erreurs/doublon"))
                .andExpect(status().isConflict())
                .andExpect(view().name("error/500"))
                .andExpect(model().attribute("status", 409))
                .andExpect(content().string(containsString("Ce matricule existe déjà.")));

        mvc.perform(get("/admin/test-erreurs/regle-metier"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error/500"))
                .andExpect(model().attribute("status", 400))
                .andExpect(content().string(containsString("Opération non autorisée.")));
    }

    @Test
    void erreurInattendueRendVue500SansFuiteTechnique() throws Exception {
        mvc.perform(get("/admin/test-erreurs/erreur-inattendue"))
                .andExpect(status().isInternalServerError())
                .andExpect(view().name("error/500"))
                .andExpect(model().attribute("status", 500))
                .andExpect(content().string(containsString("500")))
                .andExpect(content().string(containsString("Erreur interne")))
                .andExpect(content().string(not(containsString("SECRET_SSR_INTERNAL_CRASH"))))
                .andExpect(content().string(not(containsString("RuntimeException"))))
                .andExpect(content().string(not(containsString("at tn.iit."))));
    }

    @Test
    void validationFormulaireAvecBindingResultNestPasInterceptee() throws Exception {
        mvc.perform(post("/admin/test-erreurs/formulaire")
                        .with(csrf())
                        .param("nom", ""))
                .andExpect(status().isOk())
                .andExpect(content().string("binding-errors-preserved"));
    }
}
