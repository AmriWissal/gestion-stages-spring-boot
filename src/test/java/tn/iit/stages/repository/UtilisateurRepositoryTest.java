package tn.iit.stages.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import tn.iit.stages.model.entity.Enseignant;
import tn.iit.stages.model.entity.Entreprise;
import tn.iit.stages.model.entity.Etudiant;
import tn.iit.stages.model.entity.Utilisateur;
import tn.iit.stages.model.enums.Role;

@DataJpaTest
@ActiveProfiles("test")
class UtilisateurRepositoryTest {

    @Autowired TestEntityManager em;
    @Autowired UtilisateurRepository utilisateurs;
    @Autowired EtudiantRepository etudiants;
    @Autowired EnseignantRepository enseignants;
    @Autowired EntrepriseRepository entreprises;

    private <T extends Utilisateur> T compte(T compte, String email) {
        compte.setNom("Ben Salah");
        compte.setPrenom("Inès");
        compte.setEmail(email);
        compte.setMotDePasse("hachage");
        return compte;
    }

    private Etudiant etudiant(String email, String matricule) {
        Etudiant etudiant = compte(new Etudiant(), email);
        etudiant.setMatricule(matricule);
        return etudiant;
    }

    private Entreprise entreprise(String email) {
        Entreprise entreprise = new Entreprise();
        entreprise.setRaisonSociale("Alpha");
        entreprise.setVille("Sfax");
        entreprise.setEmailContact(email);
        return entreprise;
    }

    @Test
    void retrouveLeBonTypeParEmail() {
        etudiants.saveAndFlush(etudiant(" Ines@IIT.tn ", "M1"));
        em.clear();

        Utilisateur trouve = utilisateurs.findByEmail("ines@iit.tn").orElseThrow();

        assertThat(trouve).isInstanceOf(Etudiant.class);
        assertThat(trouve.getRole()).isEqualTo(Role.ETUDIANT);
        assertThat(trouve.isActif()).isTrue();
        assertThat(trouve.getDateCreation()).isNotNull();
        assertThat(trouve.getNomComplet()).isEqualTo("Inès Ben Salah");
        assertThat(enseignants.findByEmail("ines@iit.tn")).isEmpty();
    }

    @Test
    void emailUniqueEntreTousLesRoles() {
        etudiants.saveAndFlush(etudiant("ines@iit.tn", "M1"));

        assertThatThrownBy(() -> enseignants.saveAndFlush(compte(new Enseignant(), "INES@iit.tn")))
            .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void matriculeUnique() {
        etudiants.saveAndFlush(etudiant("a@iit.tn", "M1"));

        assertThatThrownBy(() -> etudiants.saveAndFlush(etudiant("b@iit.tn", "M1")))
            .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void emailDeContactUnique() {
        entreprises.saveAndFlush(entreprise("rh@alpha.tn"));

        assertThatThrownBy(() -> entreprises.saveAndFlush(entreprise("RH@alpha.tn")))
            .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void emailInvalideRefuse() {
        assertThatThrownBy(() -> etudiants.saveAndFlush(etudiant("pas-un-email", "M1")))
            .isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    void doublonsIgnorentLeCompteModifie() {
        Etudiant premier = etudiants.saveAndFlush(etudiant("a@iit.tn", "M1"));
        Etudiant second = etudiants.saveAndFlush(etudiant("b@iit.tn", "M2"));

        assertThat(utilisateurs.existsByEmailAndIdNot("a@iit.tn", premier.getId())).isFalse();
        assertThat(utilisateurs.existsByEmailAndIdNot("a@iit.tn", second.getId())).isTrue();
        assertThat(etudiants.existsByMatriculeAndIdNot("M1", premier.getId())).isFalse();
        assertThat(etudiants.existsByMatriculeAndIdNot("M1", second.getId())).isTrue();
    }
}
