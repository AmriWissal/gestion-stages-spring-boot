package tn.iit.stages.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static tn.iit.stages.Jeu.ETUDIANT;
import static tn.iit.stages.Jeu.MAINTENANT;
import static tn.iit.stages.Jeu.PROF;
import static tn.iit.stages.Jeu.enseignant;
import static tn.iit.stages.Jeu.entreprise;
import static tn.iit.stages.Jeu.etudiant;
import static tn.iit.stages.Jeu.stage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;
import tn.iit.stages.dto.response.EtapesValidees;
import tn.iit.stages.dto.response.NombreParLibelle;
import tn.iit.stages.dto.response.NombreParStatut;
import tn.iit.stages.model.entity.Enseignant;
import tn.iit.stages.model.entity.Entreprise;
import tn.iit.stages.model.entity.EtapeStage;
import tn.iit.stages.model.entity.Etudiant;
import tn.iit.stages.model.entity.Livrable;
import tn.iit.stages.model.entity.Observation;
import tn.iit.stages.model.entity.Reunion;
import tn.iit.stages.model.entity.Stage;
import tn.iit.stages.model.enums.StatutReunion;
import tn.iit.stages.model.enums.StatutStage;
import tn.iit.stages.model.enums.TypeObservation;

/** Requêtes personnalisées, contraintes et cascades des stages, sur la base H2. */
@DataJpaTest
@ActiveProfiles("test")
class StageRepositoryTest {

    @Autowired TestEntityManager em;
    @Autowired StageRepository stages;
    @Autowired EtapeStageRepository etapes;
    @Autowired ReunionRepository reunions;
    @Autowired LivrableRepository livrables;
    @Autowired EtudiantRepository etudiants;
    @Autowired EnseignantRepository enseignants;

    Enseignant sami;
    Etudiant ines;
    Entreprise alpha;
    Stage enCours;
    Stage enAttente;

    @BeforeEach
    void preparer() {
        sami = em.persist(enseignant(PROF));
        ines = em.persist(etudiant(ETUDIANT, "M1"));
        alpha = em.persist(entreprise("alpha"));
        enCours = stage(ines, alpha);
        enCours.affecterEncadrant(sami);
        em.persist(enCours);
        enAttente = em.persist(stage(em.persist(etudiant("omar@iit.tn", "M2")), em.persist(entreprise("beta"))));
        em.persist(etudiant("salma@iit.tn", "M3"));
        em.flush();
        em.clear();
    }

    /** Recharge le stage dans la session du test, après avoir vidé le cache. */
    private Stage recharger(Stage stage) {
        em.flush();
        em.clear();
        return stages.findById(stage.getId()).orElseThrow();
    }

    @Test
    void filtresCombinables() {
        assertThat(stages.filtrer(null, null, null)).hasSize(2);
        assertThat(stages.filtrer(StatutStage.EN_COURS, alpha.getId(), sami.getId()))
            .extracting(Stage::getId).containsExactly(enCours.getId());
        assertThat(stages.filtrer(StatutStage.EN_ATTENTE_AFFECTATION, alpha.getId(), null)).isEmpty();
    }

    @Test
    void stagesParEncadrantEtParEtudiant() {
        assertThat(stages.findByEncadrantEmailOrderById(PROF)).hasSize(1).first()
            .satisfies(stage -> assertThat(stage.getEtapes()).hasSize(2));
        assertThat(stages.findByEtudiantEmailOrderByDateDebutDescIdDesc(ETUDIANT)).hasSize(1);
        assertThat(stages.trouverIdEnCours(ETUDIANT)).contains(enCours.getId());
        assertThat(stages.trouverIdEnCours("omar@iit.tn")).isEmpty();
    }

    @Test
    void chargeEtLiensDesDossiers() {
        assertThat(stages.existsByEtudiantIdAndStatutIn(ines.getId(), StatutStage.ACTIFS)).isTrue();
        assertThat(stages.countByEncadrantIdAndStatutInAndIdNot(
            sami.getId(), StatutStage.ACTIFS, enAttente.getId())).isEqualTo(1);
        assertThat(stages.countByEncadrantIdAndStatutInAndIdNot(
            sami.getId(), StatutStage.ACTIFS, enCours.getId())).isZero();
        assertThat(stages.existsByEncadrantId(sami.getId())).isTrue();
        assertThat(stages.existsByEntrepriseId(alpha.getId())).isTrue();
    }

    @Test
    void verrousUtilisables() {
        assertThat(stages.verrouiller(enCours.getId())).isPresent();
        assertThat(etudiants.verrouiller(ines.getId())).isPresent();
        assertThat(enseignants.verrouiller(sami.getId())).isPresent();
    }

    @Test
    void etudiantsSansStageActif() {
        assertThat(etudiants.sansStage(StatutStage.ACTIFS)).extracting(Etudiant::getMatricule).containsExactly("M3");
        assertThat(etudiants.compterSansStage(StatutStage.ACTIFS)).isEqualTo(1);

        recharger(enCours).annuler();
        em.flush();

        assertThat(etudiants.compterSansStage(StatutStage.ACTIFS)).isEqualTo(2);
    }

    @Test
    void repartitions() {
        assertThat(stages.compterParStatut()).containsExactlyInAnyOrder(
            new NombreParStatut(StatutStage.EN_COURS, 1), new NombreParStatut(StatutStage.EN_ATTENTE_AFFECTATION, 1));
        assertThat(stages.compterParEntreprise()).containsExactly(
            new NombreParLibelle("alpha", 1), new NombreParLibelle("beta", 1));
        assertThat(stages.compterParEncadrant()).containsExactly(new NombreParLibelle("Prénom sami", 1));
    }

    @Test
    void etapesValideesSansLesStagesAnnules() {
        EtapeStage etape = recharger(enCours).getEtapes().getFirst();
        assertThat(etapes.trouverStageId(etape.getId())).contains(enCours.getId());
        etape.declarer();
        etape.valider(MAINTENANT);
        em.flush();
        assertThat(etapes.compterValidees()).isEqualTo(new EtapesValidees(1, 4));

        recharger(enAttente).annuler();
        em.flush();
        assertThat(etapes.compterValidees()).isEqualTo(new EtapesValidees(1, 2));
    }

    @Test
    void demandesEtAgendaDeLEncadrant() {
        Stage stage = recharger(enCours);
        Reunion demande = reunions.save(Reunion.demander(stage, "Question", null, null, MAINTENANT));
        Reunion planifiee = reunions.save(Reunion.planifier(stage, "Point", null, MAINTENANT, 30, "B12", null));
        em.flush();

        assertThat(reunions.demandesEnAttente(PROF)).containsExactly(demande);
        assertThat(reunions.demandesEnAttente("nadia@iit.tn")).isEmpty();
        assertThat(reunions.existsByStageIdAndStatut(stage.getId(), StatutReunion.DEMANDEE)).isTrue();
        assertThat(reunions.trouverStageId(demande.getId())).contains(stage.getId());
        assertThat(reunions.planifieesEntre(sami.getId(), MAINTENANT.minusHours(1), MAINTENANT.plusHours(1)))
            .containsExactly(planifiee);
        assertThat(reunions.compterEntre(MAINTENANT, MAINTENANT.plusDays(1))).isEqualTo(1);
        // La fin de l'intervalle est exclue
        assertThat(reunions.compterEntre(MAINTENANT.minusDays(1), MAINTENANT)).isZero();
    }

    @Test
    void suppressionDuStageAvecTousSesComposants() {
        Stage stage = recharger(enCours);
        Reunion reunion = Reunion.planifier(stage, "Point", null, MAINTENANT, 30, "B12", null);
        new Observation(stage, stage.getEncadrant(), TypeObservation.OBSERVATION, "Texte", MAINTENANT)
            .setReunion(reunion);
        Livrable livrable = new Livrable(stage, MAINTENANT);
        livrable.setTitre("Rapport");
        livrable.setUrl("https://documents.example/rapport");
        livrable.setEtape(stage.getEtapes().getFirst());
        livrable.declarerAvancement(40, "Début", null, MAINTENANT);

        Stage complet = recharger(stage);
        Livrable enregistre = complet.getLivrables().getFirst();
        assertThat(enregistre.getPourcentageCourant()).isEqualTo(40);
        assertThat(livrables.trouverStageId(enregistre.getId())).contains(stage.getId());

        stages.delete(complet);
        em.flush();

        assertThat(livrables.count()).isZero();
        assertThat(reunions.count()).isZero();
        // Il reste les deux étapes de l'autre stage
        assertThat(etapes.count()).isEqualTo(2);
    }

    @Test
    void livrableRetireDuStageEstSupprime() {
        Stage stage = recharger(enCours);
        Livrable livrable = new Livrable(stage, MAINTENANT);
        livrable.setTitre("Rapport");
        livrable.setUrl("https://documents.example/rapport");
        stage = recharger(stage);

        stage.getLivrables().clear();
        em.flush();

        assertThat(livrables.count()).isZero();
    }

    @Test
    void dossierLieAUnStageNonSupprimable() {
        etudiants.deleteById(ines.getId());
        assertThatThrownBy(etudiants::flush).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void deuxEtapesNOntPasLeMemeRang() {
        Object etape = recharger(enCours).getEtapes().getLast();
        ReflectionTestUtils.setField(etape, "ordre", 1);
        assertThatThrownBy(etapes::flush).isInstanceOf(DataIntegrityViolationException.class);
    }
}
