package tn.iit.stages;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.config.DonneesDemo;
import tn.iit.stages.dto.request.AvancementRequest;
import tn.iit.stages.dto.request.LivrableRequest;
import tn.iit.stages.dto.response.AvancementDTO;
import tn.iit.stages.dto.response.LivrableDTO;
import tn.iit.stages.dto.response.NombreParLibelle;
import tn.iit.stages.dto.response.StageDetailDTO;
import tn.iit.stages.dto.response.StatistiquesDTO;
import tn.iit.stages.model.enums.StatutStage;
import tn.iit.stages.repository.StageRepository;
import tn.iit.stages.repository.UtilisateurRepository;
import tn.iit.stages.service.AvancementService;
import tn.iit.stages.service.LivrableService;
import tn.iit.stages.service.StageService;
import tn.iit.stages.service.StatistiqueService;
import tn.iit.stages.service.SuiviService;

/** Parcours des trois rôles sur les données de démonstration : pages, services et base H2. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:demo;MODE=MySQL;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@ActiveProfiles({"test", "demo"})
@Transactional
class ParcoursDemoTest {

    private static final String SAMI = "sami.karray@iit.tn";
    private static final String INES = "ines.haddad@iit.tn";

    @Autowired MockMvc mvc;
    @Autowired DonneesDemo donnees;
    @Autowired UtilisateurRepository utilisateurs;
    @Autowired StageRepository stages;
    @Autowired StageService stageService;
    @Autowired SuiviService suivi;
    @Autowired AvancementService avancements;
    @Autowired LivrableService livrables;
    @Autowired StatistiqueService statistiques;

    private static RequestPostProcessor prof(String email) {
        return user(email).roles("ENSEIGNANT");
    }

    @Test
    void donneesCreeesUneSeuleFois() {
        donnees.run();
        assertThat(utilisateurs.count()).isEqualTo(12);
        assertThat(stages.count()).isEqualTo(7);
    }

    @Test
    void connexionDesTroisRoles() throws Exception {
        mvc.perform(formLogin().user("ADMIN@iit.tn").password("Demo2026!")).andExpect(redirectedUrl("/admin"));
        mvc.perform(formLogin().user(SAMI).password("Demo2026!")).andExpect(redirectedUrl("/enseignant"));
        mvc.perform(formLogin().user(INES).password("Demo2026!")).andExpect(redirectedUrl("/etudiant/index.html"));
        mvc.perform(formLogin().user(INES).password("faux")).andExpect(redirectedUrl("/login?error"));
    }

    /** Chiffres comptés à la main dans {@link DonneesDemo}. */
    @Test
    void statistiquesJustes() {
        StatistiquesDTO stats = statistiques.consulter();

        assertThat(stats.totalStages()).isEqualTo(7);
        // 1 + 0 + 0 + 2 + 0 + 4 étapes validées sur 6 stages de 4 étapes
        assertThat(stats.tauxEtapesValidees()).isEqualByComparingTo("29.2");
        // Mehdi n'a aucun stage et celui de Rania est annulé
        assertThat(stats.etudiantsSansStage()).isEqualTo(2);
        assertThat(stats.parStatut()).extracting(NombreParLibelle::nombre).containsExactly(1L, 4L, 1L, 1L);
        assertThat(stats.parEncadrant()).extracting(NombreParLibelle::nombre).containsExactly(3L, 3L);
        assertThat(stats.parEntreprise()).extracting(NombreParLibelle::nombre).containsExactly(2L, 2L, 2L, 1L);
    }

    @Test
    void administrateurCreeEtAffecteUnStage() throws Exception {
        long mehdi = utilisateurs.findByEmail("mehdi.fourati@iit.tn").orElseThrow().getId();
        long sami = utilisateurs.findByEmail(SAMI).orElseThrow().getId();
        long entreprise = stages.findAll().getFirst().getEntreprise().getId();
        RequestPostProcessor admin = user("admin@iit.tn").roles("ADMIN");

        mvc.perform(post("/admin/stages").with(admin).with(csrf()).param("etudiantId", "" + mehdi)
            .param("entrepriseId", "" + entreprise).param("sujet", "Nouveau sujet")
            .param("debut", "2027-02-01").param("fin", "2027-05-31")).andExpect(redirectedUrl("/admin/stages"));
        long cree = stages.findByEtudiantEmailOrderByDateDebutDescIdDesc("mehdi.fourati@iit.tn").getFirst().getId();
        mvc.perform(post("/admin/stages/" + cree + "/affectation").with(admin).with(csrf())
            .param("enseignantId", "" + sami)).andExpect(flash().attributeExists("success"));

        assertThat(stages.findById(cree).orElseThrow().getStatut()).isEqualTo(StatutStage.EN_COURS);
        for (String page : new String[] {"/admin/stages", "/admin/stages/" + cree, "/admin/stages/nouveau",
                "/admin/stages/" + cree + "/affectation", "/admin/statistiques", "/admin/enseignants/" + sami}) {
            mvc.perform(get(page).with(admin)).andExpect(status().isOk());
        }
    }

    @Test
    void enseignantSuitSonStage() throws Exception {
        long stageId = stages.trouverIdEnCours(INES).orElseThrow();
        String fiche = "/enseignant/stages/" + stageId;
        String etape = "/enseignant/etapes/" + stageService.consulterPourEncadrant(stageId, SAMI).etapes().get(1).id();
        long demande = suivi.listerDemandesEnAttente(SAMI).getFirst().id();

        for (String page : new String[] {"/enseignant", "/enseignant/stages", fiche, "/enseignant/reunions",
                "/enseignant/reunions/" + stageId, "/enseignant/reunions/" + stageId + "/nouvelle"}) {
            mvc.perform(get(page).with(prof(SAMI))).andExpect(status().isOk());
        }
        mvc.perform(post(etape + "/valider").with(prof(SAMI)).with(csrf()).param("confirmation", "true"))
            .andExpect(redirectedUrl(fiche)).andExpect(flash().attributeExists("success"));
        mvc.perform(post(fiche + "/observations").with(prof(SAMI)).with(csrf()).param("type", "RECOMMANDATION")
            .param("contenu", "Préparer la démonstration")).andExpect(flash().attributeExists("success"));
        mvc.perform(post(fiche + "/demandes/" + demande + "/accepter").with(prof(SAMI)).with(csrf())
            .param("dateHeure", LocalDateTime.now().plusDays(9).truncatedTo(ChronoUnit.MINUTES).toString())
            .param("lieu", "Salle B12")).andExpect(flash().attributeExists("success"));

        StageDetailDTO apres = stageService.consulterPourEtudiant(INES);
        assertThat(apres.stage().tauxAvancement()).isEqualTo(50);
        assertThat(apres.observations()).hasSize(3);
        assertThat(suivi.listerDemandesEnAttente(SAMI)).isEmpty();
    }

    @Test
    void autreEnseignantNAPasAccesAuStage() throws Exception {
        long stageId = stages.trouverIdEnCours(INES).orElseThrow();
        long etape = stageService.consulterPourEncadrant(stageId, SAMI).etapes().get(1).id();
        RequestPostProcessor nadia = prof("nadia.jaziri@iit.tn");

        mvc.perform(get("/enseignant/stages/" + stageId).with(nadia)).andExpect(status().isNotFound());
        mvc.perform(post("/enseignant/etapes/" + etape + "/valider").with(nadia).with(csrf())
            .param("confirmation", "true")).andExpect(status().isForbidden());
    }

    @Test
    void declarationsDeLEtudiantVuesParLEncadrant() {
        long stageId = stages.trouverIdEnCours(INES).orElseThrow();

        LivrableDTO rapport = livrables.ajouter(
            new LivrableRequest("Rapport", "https://documents.example/rapport", null, null), INES);
        AvancementDTO avancement = avancements.declarer(rapport.id(), new AvancementRequest(20, "Plan", null), INES);

        assertThat(avancement.id()).isNotNull();
        assertThat(stageService.consulterPourEncadrant(stageId, SAMI).livrables())
            .filteredOn(livrable -> livrable.id().equals(rapport.id()))
            .singleElement().satisfies(livrable -> assertThat(livrable.pourcentageCourant()).isEqualTo(20));
    }
}
