package tn.iit.stages;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.springframework.test.util.ReflectionTestUtils;
import tn.iit.stages.exception.Regle;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.model.entity.Enseignant;
import tn.iit.stages.model.entity.Entreprise;
import tn.iit.stages.model.entity.Etudiant;
import tn.iit.stages.model.entity.Stage;
import tn.iit.stages.model.entity.Utilisateur;

/** Fabrique d'objets pour les tests. */
public final class Jeu {

    /** Instant fixe des tests : 1er mars 2027 à 10 h. */
    public static final LocalDateTime MAINTENANT = LocalDateTime.of(2027, 3, 1, 10, 0);
    public static final Clock HORLOGE =
        Clock.fixed(MAINTENANT.atZone(ZoneId.of("Africa/Tunis")).toInstant(), ZoneId.of("Africa/Tunis"));

    public static final String PROF = "sami@iit.tn";
    public static final String AUTRE_PROF = "nadia@iit.tn";
    public static final String ETUDIANT = "ines@iit.tn";

    private Jeu() {
    }

    public static <T extends Utilisateur> T compte(T compte, String email) {
        compte.setPrenom("Prénom");
        compte.setNom(email.substring(0, email.indexOf('@')));
        compte.setEmail(email);
        compte.setMotDePasse("hachage");
        return compte;
    }

    public static Enseignant enseignant(String email) {
        return compte(new Enseignant(), email);
    }

    public static Etudiant etudiant(String email, String matricule) {
        Etudiant etudiant = compte(new Etudiant(), email);
        etudiant.setMatricule(matricule);
        return etudiant;
    }

    public static Entreprise entreprise(String nom) {
        Entreprise entreprise = new Entreprise();
        entreprise.setRaisonSociale(nom);
        entreprise.setVille("Sfax");
        entreprise.setEmailContact(nom + "@societe.example");
        return entreprise;
    }

    /** Stage en attente d'encadrant, avec deux étapes. */
    public static Stage stage(Etudiant etudiant, Entreprise entreprise) {
        Stage stage = new Stage();
        stage.setEtudiant(etudiant);
        stage.setEntreprise(entreprise);
        stage.setSujet("Sujet");
        stage.setDateDebut(LocalDate.of(2027, 2, 1));
        stage.setDateFin(LocalDate.of(2027, 5, 31));
        stage.ajouterEtape("Analyse", null, null);
        stage.ajouterEtape("Réalisation", null, null);
        return stage;
    }

    /** Stage en cours, avec les identifiants que la base aurait donnés : stage 1, étapes 11 et 12. */
    public static Stage stageEnCours() {
        Stage stage = avecId(stage(avecId(etudiant(ETUDIANT, "M1"), 5L), avecId(entreprise("alpha"), 7L)), 1L);
        avecId(stage.getEtapes().get(0), 11L);
        avecId(stage.getEtapes().get(1), 12L);
        stage.affecterEncadrant(avecId(enseignant(PROF), 9L));
        return stage;
    }

    public static <T> T avecId(T objet, Long id) {
        ReflectionTestUtils.setField(objet, "id", id);
        return objet;
    }

    /** Vérifie que l'opération est refusée par la règle attendue. */
    public static void refuse(Regle regle, ThrowingCallable operation) {
        assertThatThrownBy(operation).isInstanceOfSatisfying(RegleMetierException.class,
            ex -> assertThat(ex.getRegle()).isEqualTo(regle));
    }
}
