package tn.iit.stages.controller.web.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.dto.form.EtudiantForm;
import tn.iit.stages.model.entity.Enseignant;
import tn.iit.stages.model.entity.Entreprise;
import tn.iit.stages.model.entity.Etudiant;
import tn.iit.stages.repository.EnseignantRepository;
import tn.iit.stages.repository.EntrepriseRepository;
import tn.iit.stages.repository.EtudiantRepository;
import tn.iit.stages.service.EtudiantService;

/** Parcours complet : page, contrôleur, adaptateur, service et base H2. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(roles = "ADMIN")
class DossiersAdministrateurTest {

    @Autowired MockMvc mvc;
    @Autowired EtudiantService service;
    @Autowired EtudiantRepository etudiants;
    @Autowired EnseignantRepository enseignants;
    @Autowired EntrepriseRepository entreprises;

    private ResultActions etudiant(String url, String matricule, String nom, String email) throws Exception {
        return mvc.perform(post(url).with(csrf()).param("matricule", matricule).param("nom", nom)
            .param("prenom", "Inès").param("email", email).param("motDePasse", "secret"));
    }

    @Test
    void cycleDeVieDUnEtudiant() throws Exception {
        etudiant("/admin/etudiants", "M1", "Haddad", "ines@iit.tn")
            .andExpect(redirectedUrl("/admin/etudiants"));
        Etudiant cree = etudiants.findByEmail("ines@iit.tn").orElseThrow();

        mvc.perform(get("/admin/etudiants").param("q", "HADD")).andExpect(status().isOk())
            .andExpect(content().string(containsString("ines@iit.tn")));
        mvc.perform(get("/admin/etudiants").param("q", "zzz"))
            .andExpect(content().string(not(containsString("ines@iit.tn"))));

        etudiant("/admin/etudiants/" + cree.getId() + "/modifier", "M1", "Trabelsi", "ines@iit.tn")
            .andExpect(redirectedUrl("/admin/etudiants"));
        assertThat(cree.getNom()).isEqualTo("Trabelsi");

        mvc.perform(post("/admin/etudiants/" + cree.getId() + "/supprimer").with(csrf()).param("confirmer", "true"))
            .andExpect(flash().attributeExists("success"));
        assertThat(etudiants.count()).isZero();
    }

    @Test
    void doublonsAffichesSurLeBonChamp() throws Exception {
        etudiant("/admin/etudiants", "M1", "Haddad", "ines@iit.tn");

        etudiant("/admin/etudiants", "M2", "Autre", "INES@iit.tn")
            .andExpect(model().attributeHasFieldErrors("saisie", "email"));
        etudiant("/admin/etudiants", "M1", "Autre", "autre@iit.tn")
            .andExpect(model().attributeHasFieldErrors("saisie", "matricule"));
        assertThat(etudiants.count()).isEqualTo(1);
    }

    @Test
    void modificationConserveLesChampsAbsentsDeLaPage() throws Exception {
        Long id = service.creer(new EtudiantForm("M1", "Haddad", "Inès", "ines@iit.tn",
            "20123456", "3GL", "Génie logiciel", "secret")).id();

        etudiant("/admin/etudiants/" + id + "/modifier", "M1", "Trabelsi", "ines@iit.tn");

        assertThat(service.consulter(id)).satisfies(d -> {
            assertThat(d.telephone()).isEqualTo("20123456");
            assertThat(d.niveau()).isEqualTo("3GL");
            assertThat(d.filiere()).isEqualTo("Génie logiciel");
        });
    }

    @Test
    void cycleDeVieDUnEnseignant() throws Exception {
        for (String departement : new String[] {"Informatique", "Réseaux"}) {
            Enseignant existant = enseignants.findByEmail("sami@iit.tn").orElse(null);
            String url = existant == null ? "" : "/" + existant.getId() + "/modifier";
            mvc.perform(post("/admin/enseignants" + url).with(csrf()).param("nom", "Karray").param("prenom", "Sami")
                .param("email", "sami@iit.tn").param("departement", departement).param("motDePasse", "secret"))
                .andExpect(redirectedUrl("/admin/enseignants"));
        }
        Enseignant enseignant = enseignants.findByEmail("sami@iit.tn").orElseThrow();
        assertThat(enseignant.getDepartement()).isEqualTo("Réseaux");

        mvc.perform(get("/admin/enseignants").param("q", "sami k"))
            .andExpect(content().string(containsString("sami@iit.tn")));
        mvc.perform(get("/admin/enseignants/" + enseignant.getId())).andExpect(status().isOk());
        mvc.perform(post("/admin/enseignants/" + enseignant.getId() + "/supprimer").with(csrf())
            .param("confirmer", "true")).andExpect(flash().attributeExists("success"));
        assertThat(enseignants.count()).isZero();
    }

    @Test
    void cycleDeVieDUneEntreprise() throws Exception {
        for (String ville : new String[] {"Sfax", "Tunis"}) {
            String url = entreprises.findAll().stream().findFirst()
                .map(e -> "/" + e.getId() + "/modifier").orElse("");
            mvc.perform(post("/admin/entreprises" + url).with(csrf()).param("raisonSociale", "Alpha")
                .param("ville", ville).param("emailContact", "rh@alpha.tn").param("tuteurEmail", ""))
                .andExpect(redirectedUrl("/admin/entreprises"));
        }
        Entreprise entreprise = entreprises.findAll().getFirst();
        assertThat(entreprise.getVille()).isEqualTo("Tunis");
        assertThat(entreprise.getTuteurEmail()).isNull();

        mvc.perform(post("/admin/entreprises").with(csrf()).param("raisonSociale", "Beta")
            .param("ville", "Sfax").param("emailContact", "RH@alpha.tn"))
            .andExpect(model().attributeHasFieldErrors("saisie", "emailContact"));
        mvc.perform(post("/admin/entreprises/" + entreprise.getId() + "/supprimer").with(csrf())
            .param("confirmer", "true")).andExpect(flash().attributeExists("success"));
        assertThat(entreprises.count()).isZero();
    }

    @Test
    void dossierAbsent() throws Exception {
        mvc.perform(get("/admin/etudiants/999")).andExpect(status().isNotFound());
        mvc.perform(post("/admin/entreprises/999/supprimer").with(csrf()).param("confirmer", "true"))
            .andExpect(flash().attributeExists("error"));
    }
}
