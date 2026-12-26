package tn.iit.stages;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.repository.StageRepository;
import tn.iit.stages.service.StageService;

/** Déclaration d'une étape par l'étudiant, puis validation par son encadrant. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:declaration;MODE=MySQL;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@ActiveProfiles({"test", "demo"})
@Transactional
class DeclarationEtapeTest {

    private static final String OMAR = "omar.trabelsi@iit.tn";
    private static final String SAMI = "sami.karray@iit.tn";

    @Autowired MockMvc mvc;
    @Autowired StageRepository stages;
    @Autowired StageService stageService;

    private static RequestPostProcessor etudiant(String email) {
        return user(email).roles("ETUDIANT");
    }

    /** Rang 0 : étape déjà déclarée dans les données de démonstration. Rang 1 : étape à faire. */
    private String declaration(int rang) {
        long stageId = stages.trouverIdEnCours(OMAR).orElseThrow();
        return "/api/etudiant/etapes/"
            + stageService.consulterPourEncadrant(stageId, SAMI).etapes().get(rang).id() + "/declaration";
    }

    @Test
    void etudiantDeclarePuisEncadrantValide() throws Exception {
        long stageId = stages.trouverIdEnCours(OMAR).orElseThrow();
        var etapes = stageService.consulterPourEncadrant(stageId, SAMI).etapes();

        mvc.perform(post(declaration(1)).with(etudiant(OMAR)).with(csrf()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("DECLAREE"));

        for (int rang = 0; rang < 2; rang++) {
            mvc.perform(post("/enseignant/etapes/" + etapes.get(rang).id() + "/valider")
                    .with(user(SAMI).roles("ENSEIGNANT")).with(csrf()).param("confirmation", "true"))
                .andExpect(flash().attributeExists("success"));
        }
    }

    @Test
    void etapeDejaDeclareeRefusee() throws Exception {
        mvc.perform(post(declaration(0)).with(etudiant(OMAR)).with(csrf()))
            .andExpect(status().isBadRequest());
    }

    @Test
    void etapeDUnAutreEtudiantOuSansJetonRefusee() throws Exception {
        mvc.perform(post(declaration(1)).with(etudiant("ines.haddad@iit.tn")).with(csrf()))
            .andExpect(status().isForbidden());
        mvc.perform(post(declaration(1)).with(etudiant(OMAR))).andExpect(status().isForbidden());
        mvc.perform(post("/api/etudiant/etapes/999999/declaration").with(etudiant(OMAR)).with(csrf()))
            .andExpect(status().isNotFound());
    }

    /** Les messages restent en français, même avec un navigateur réglé en anglais. */
    @Test
    void messagesDesFormulairesEnFrancais() throws Exception {
        long stageId = stages.trouverIdEnCours(OMAR).orElseThrow();

        mvc.perform(post("/admin/stages").with(user("admin@iit.tn").roles("ADMIN")).with(csrf())
                .locale(Locale.ENGLISH).param("sujet", ""))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Sujet obligatoire.")))
            .andExpect(content().string(not(containsString("must not"))));
        mvc.perform(post("/enseignant/reunions/" + stageId + "/nouvelle")
                .with(user(SAMI).roles("ENSEIGNANT")).with(csrf())
                .locale(Locale.ENGLISH).param("objet", "").param("lieu", "Salle B12"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Objet obligatoire.")))
            .andExpect(content().string(not(containsString("must not"))));
    }
}
