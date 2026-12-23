package tn.iit.stages.controller.web;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.iit.stages.controller.web.admin.*;
import tn.iit.stages.controller.web.enseignant.*;

import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest
@ContextConfiguration(classes = {
    AccueilController.class, EtudiantController.class, EnseignantController.class,
    EntrepriseController.class, StageController.class, StatistiquesController.class,
    EncadrementController.class, ReunionController.class, SuiviPedagogiqueController.class,
    EnseignantSuiviController.class
})
@WithMockUser(username = "admin", roles = "ADMIN")
class ControleursSsrTest {
    @Autowired MockMvc mvc;
    @MockitoBean EtudiantsVue etudiants;
    @MockitoBean EnseignantsVue enseignants;
    @MockitoBean EntreprisesVue entreprises;
    @MockitoBean StagesVue stages;
    @MockitoBean StatistiquesVue statistiques;
    @MockitoBean EncadrementVue suivi;
    @MockitoBean ReunionsVue agenda;
    @MockitoBean SuiviPedagogiqueVue pedagogie;
    @MockitoBean DemandesReunionVue demandes;

    @Test void accueilAdmin() throws Exception {
        mvc.perform(get("/admin")).andExpect(status().isOk())
            .andExpect(view().name("admin/accueil"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"etudiants", "enseignants", "entreprises"})
    void creationInvalide(String rubrique) throws Exception {
        mvc.perform(post("/admin/" + rubrique).with(csrf()).param("nom", "")
                .param("raisonSociale", "").param("email", "invalide"))
            .andExpect(status().isOk())
            .andExpect(view().name("admin/" + rubrique + "/formulaire"))
            .andExpect(model().attributeHasErrors("saisie"));
        verifyNoInteractions(etudiants, enseignants, entreprises);
    }

    @Test void stageSansSujet() throws Exception {
        mvc.perform(post("/admin/stages").with(csrf()).param("sujet", " "))
            .andExpect(status().isOk()).andExpect(view().name("admin/stages/formulaire"))
            .andExpect(model().attributeHasFieldErrors("stage", "sujet", "debut", "fin"))
            .andExpect(model().attributeExists("entreprises", "etudiants"));
        verify(stages, never()).creer(any());
    }

    @Test void filtresEtPagination() throws Exception {
        var date = LocalDate.of(2027, 2, 1);
        var donnees = java.util.stream.LongStream.rangeClosed(1, 14)
            .mapToObj(i -> new StagesVue.Ligne(i, "Projet " + i, "Nom " + i,
                i == 1 ? "Beta" : "Alpha", date, date.plusMonths(3),
                i == 2 ? "Amel" : "Sami", i == 3 ? "TERMINE" : "EN_COURS", "Sujet"))
            .toList();
        when(stages.stages()).thenReturn(donnees);
        mvc.perform(get("/admin/stages").param("statut", "EN_COURS")
                .param("entreprise", "Alpha").param("encadrant", "Sami").param("page", "2"))
            .andExpect(status().isOk()).andExpect(view().name("admin/stages/liste"))
            .andExpect(model().attribute("total", 11))
            .andExpect(model().attribute("stages", List.of(donnees.get(13))))
            .andExpect(content().string(containsString("statut=EN_COURS&amp;entreprise=Alpha&amp;encadrant=Sami&amp;page=1")));
    }

    @Test void statistiquesVides() throws Exception {
        var vide = new StatistiquesVue.Tableau(0, null, 0, 0, List.of(), List.of(), List.of());
        when(statistiques.consulter()).thenReturn(vide);
        mvc.perform(get("/admin/statistiques")).andExpect(status().isOk())
            .andExpect(view().name("admin/statistiques")).andExpect(model().attribute("stats", vide))
            .andExpect(content().string(containsString("Aucun stage enregistré")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"etudiants", "enseignants", "entreprises", "statistiques"})
    void enseignantSansAccesAdmin(String page) throws Exception {
        mvc.perform(get("/admin/" + page).with(user("prof").roles("ENSEIGNANT")))
            .andExpect(status().isForbidden());
    }

    private EncadrementVue.Resume dossier(long id, String login) {
        return new EncadrementVue.Resume(id, login, "Inès", "IIT-101", "Alpha", "Portail", 40);
    }

    @Test @WithMockUser(username = "prof", roles = "ENSEIGNANT")
    void uniquementSesStagiaires() throws Exception {
        var stage = dossier(7, "prof");
        when(suivi.lister("prof")).thenReturn(List.of(stage, dossier(8, "autre")));
        mvc.perform(get("/enseignant/stages")).andExpect(status().isOk())
            .andExpect(view().name("enseignant/stages/liste"))
            .andExpect(model().attribute("stages", List.of(stage)));
    }

    @Test @WithMockUser(username = "prof", roles = "ENSEIGNANT")
    void accueilReunions() throws Exception {
        when(suivi.lister("prof")).thenReturn(List.of());
        mvc.perform(get("/enseignant/reunions")).andExpect(status().isOk())
            .andExpect(view().name("enseignant/reunions/accueil"))
            .andExpect(model().attribute("disponible", true))
            .andExpect(model().attribute("stages", empty()));
    }

    @Test @WithMockUser(username = "prof", roles = "ENSEIGNANT")
    void validerEtape() throws Exception {
        when(pedagogie.validerEtape(12L, "prof")).thenReturn(
            new SuiviPedagogiqueVue.Resultat(SuiviPedagogiqueVue.Code.OK, 7L));
        mvc.perform(post("/enseignant/etapes/12/valider").with(csrf()).param("confirmation", "true"))
            .andExpect(status().isFound()).andExpect(redirectedUrl("/enseignant/stages/7"))
            .andExpect(flash().attributeExists("success"));
        verify(pedagogie).validerEtape(12L, "prof");
    }

    @Test @WithMockUser(roles = "ETUDIANT")
    void validationInterdite() throws Exception {
        mvc.perform(post("/enseignant/etapes/12/valider").with(csrf()).param("confirmation", "true"))
            .andExpect(status().isForbidden());
        verifyNoInteractions(pedagogie);
    }

    @Test @WithMockUser(username = "prof", roles = "ENSEIGNANT")
    void refusSansMotif() throws Exception {
        when(suivi.lister("prof")).thenReturn(List.of(dossier(7, "prof")));
        mvc.perform(post("/enseignant/stages/7/demandes/4/refuser").with(csrf()).param("motif", " "))
            .andExpect(redirectedUrl("/enseignant/stages/7"))
            .andExpect(flash().attributeExists("error"));
        verifyNoInteractions(demandes);
    }
}
