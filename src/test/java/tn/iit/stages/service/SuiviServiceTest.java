package tn.iit.stages.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;
import static tn.iit.stages.Jeu.AUTRE_PROF;
import static tn.iit.stages.Jeu.ETUDIANT;
import static tn.iit.stages.Jeu.HORLOGE;
import static tn.iit.stages.Jeu.MAINTENANT;
import static tn.iit.stages.Jeu.PROF;
import static tn.iit.stages.Jeu.avecId;
import static tn.iit.stages.Jeu.refuse;
import static tn.iit.stages.Jeu.stageEnCours;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.iit.stages.dto.form.ReunionForm;
import tn.iit.stages.dto.request.DemandeReunionRequest;
import tn.iit.stages.dto.response.ObservationDTO;
import tn.iit.stages.dto.response.ReunionDTO;
import tn.iit.stages.exception.AccesRefuseException;
import tn.iit.stages.exception.Regle;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.mapper.SuiviMapper;
import tn.iit.stages.model.entity.EtapeStage;
import tn.iit.stages.model.entity.Reunion;
import tn.iit.stages.model.entity.Stage;
import tn.iit.stages.model.enums.StatutEtape;
import tn.iit.stages.model.enums.StatutReunion;
import tn.iit.stages.model.enums.StatutStage;
import tn.iit.stages.model.enums.TypeObservation;
import tn.iit.stages.repository.EnseignantRepository;
import tn.iit.stages.repository.EtapeStageRepository;
import tn.iit.stages.repository.ObservationRepository;
import tn.iit.stages.repository.ReunionRepository;
import tn.iit.stages.repository.StageRepository;
import tn.iit.stages.service.impl.SuiviServiceImpl;

/** Règles des étapes, des observations, des réunions et des demandes de réunion. */
@ExtendWith(MockitoExtension.class)
class SuiviServiceTest {

    private static final LocalDateTime DEMAIN = MAINTENANT.plusDays(1);

    @Mock StageRepository stages;
    @Mock EtapeStageRepository etapes;
    @Mock ReunionRepository reunions;
    @Mock ObservationRepository observations;
    @Mock EnseignantRepository enseignants;
    Stage stage;
    SuiviService service;

    @BeforeEach
    void preparer() {
        stage = stageEnCours();
        service = new SuiviServiceImpl(new AccesStage(stages), etapes, reunions, observations, enseignants,
            new SuiviMapper(), HORLOGE);
        lenient().when(stages.verrouiller(1L)).thenReturn(Optional.of(stage));
        lenient().when(stages.findById(1L)).thenReturn(Optional.of(stage));
        lenient().when(stages.trouverIdEnCours(ETUDIANT)).thenReturn(Optional.of(1L));
        lenient().when(etapes.trouverStageId(any())).thenReturn(Optional.of(1L));
        lenient().when(reunions.trouverStageId(any())).thenReturn(Optional.of(1L));
        lenient().when(reunions.save(any())).thenAnswer(appel -> appel.getArgument(0));
        lenient().when(observations.save(any())).thenAnswer(appel -> appel.getArgument(0));
    }

    private static ReunionForm form(LocalDateTime date, String lieu, String lien) {
        return new ReunionForm("Point", null, date, 30, lieu, lien);
    }

    /** Réunion planifiée, retrouvée par le service avec l'identifiant donné. */
    private Reunion planifiee(Long id, LocalDateTime date) {
        Reunion reunion = avecId(Reunion.planifier(stage, "Point", null, date, 30, "B12", null), id);
        lenient().when(reunions.findById(id)).thenReturn(Optional.of(reunion));
        return reunion;
    }

    private Reunion demandee(Long id) {
        Reunion reunion = avecId(Reunion.demander(stage, "Question", null, DEMAIN, MAINTENANT), id);
        lenient().when(reunions.findById(id)).thenReturn(Optional.of(reunion));
        return reunion;
    }

    // Étapes

    @Test
    void validationDansLOrdreJusquALaFinDuStage() {
        stage.getEtapes().forEach(EtapeStage::declarer);

        refuse(Regle.ETAPE_PRECEDENTE_NON_VALIDEE, () -> service.validerEtape(12L, PROF));
        service.validerEtape(11L, PROF);
        assertThat(stage.getTauxAvancement()).isEqualTo(50);
        assertThat(stage.getStatut()).isEqualTo(StatutStage.EN_COURS);

        service.validerEtape(12L, PROF);
        assertThat(stage.getStatut()).isEqualTo(StatutStage.TERMINE);
        refuse(Regle.ETAPE_DEJA_VALIDEE, () -> service.validerEtape(12L, PROF));
    }

    @Test
    void etapeNonDeclareeNiValideeNiRejetee() {
        refuse(Regle.ETAPE_NON_DECLAREE, () -> service.validerEtape(11L, PROF));
        refuse(Regle.ETAPE_NON_DECLAREE, () -> service.rejeterEtape(11L, "À revoir", PROF));
    }

    @Test
    void etapeRejeteeAvecUnMotif() {
        EtapeStage etape = stage.getEtapes().getFirst();
        etape.declarer();

        refuse(Regle.DONNEE_INVALIDE, () -> service.rejeterEtape(11L, " ", PROF));
        service.rejeterEtape(11L, "À compléter", PROF);

        assertThat(etape.getStatut()).isEqualTo(StatutEtape.REJETEE);
        assertThat(etape.getMotifRejet()).isEqualTo("À compléter");
    }

    @Test
    void autreEncadrantRefusePartout() {
        planifiee(20L, DEMAIN);
        List<ThrowingCallable> operations = List.of(
            () -> service.trouverStageDeLEtape(11L, AUTRE_PROF),
            () -> service.validerEtape(11L, AUTRE_PROF),
            () -> service.rejeterEtape(11L, "Motif", AUTRE_PROF),
            () -> service.ajouterObservation(1L, TypeObservation.OBSERVATION, "Texte", AUTRE_PROF),
            () -> service.listerReunions(1L, AUTRE_PROF),
            () -> service.planifierReunion(1L, form(DEMAIN, "B12", null), AUTRE_PROF),
            () -> service.modifierReunion(20L, form(DEMAIN, "B12", null), AUTRE_PROF),
            () -> service.annulerReunion(20L, AUTRE_PROF),
            () -> service.enregistrerCompteRendu(20L, "Texte", AUTRE_PROF),
            () -> service.accepterDemande(20L, DEMAIN, "B12", null, AUTRE_PROF),
            () -> service.refuserDemande(20L, "Motif", AUTRE_PROF));

        assertThat(operations).allSatisfy(operation ->
            assertThatThrownBy(operation).isInstanceOf(AccesRefuseException.class));
    }

    @Test
    void dossiersInconnus() {
        when(etapes.trouverStageId(99L)).thenReturn(Optional.empty());
        when(reunions.trouverStageId(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.validerEtape(99L, PROF)).isInstanceOf(RessourceIntrouvableException.class);
        assertThatThrownBy(() -> service.annulerReunion(99L, PROF)).isInstanceOf(RessourceIntrouvableException.class);
    }

    // Observations

    @Test
    void observationSigneeParLEncadrant() {
        ObservationDTO ajoutee =
            service.ajouterObservation(1L, TypeObservation.RECOMMANDATION, " Écrire des tests ", PROF);

        assertThat(ajoutee.contenu()).isEqualTo("Écrire des tests");
        assertThat(ajoutee.auteur()).isEqualTo("Prénom sami");
        assertThat(stage.getObservations()).hasSize(1);
    }

    @Test
    void observationVideOuSurUnStageAnnuleRefusee() {
        refuse(Regle.DONNEE_INVALIDE, () -> service.ajouterObservation(1L, TypeObservation.OBSERVATION, " ", PROF));
        stage.annuler();
        refuse(Regle.STATUT_INCOMPATIBLE,
            () -> service.ajouterObservation(1L, TypeObservation.OBSERVATION, "Texte", PROF));
    }

    // Réunions

    @Test
    void reunionPlanifieeEtListee() {
        demandee(21L);

        ReunionDTO reunion = service.planifierReunion(1L, form(DEMAIN, " B12 ", ""), PROF);

        assertThat(reunion.statut()).isEqualTo(StatutReunion.PLANIFIEE);
        assertThat(reunion.lieu()).isEqualTo("B12");
        assertThat(reunion.lienVisio()).isNull();
        // La demande en attente a son propre écran
        assertThat(service.listerReunions(1L, PROF)).hasSize(1);
    }

    @Test
    void rendezVousInvalideRefuse() {
        refuse(Regle.DATE_INVALIDE, () -> service.planifierReunion(1L, form(MAINTENANT, "B12", null), PROF));
        refuse(Regle.DONNEE_INVALIDE, () -> service.planifierReunion(1L, form(DEMAIN, " ", null), PROF));
        refuse(Regle.DONNEE_INVALIDE,
            () -> service.planifierReunion(1L, form(DEMAIN, null, "javascript:alert(1)"), PROF));
        refuse(Regle.DONNEE_INVALIDE,
            () -> service.planifierReunion(1L, new ReunionForm("Point", null, DEMAIN, 0, "B12", null), PROF));
        stage.annuler();
        refuse(Regle.STATUT_INCOMPATIBLE, () -> service.planifierReunion(1L, form(DEMAIN, "B12", null), PROF));
    }

    @Test
    void creneauOccupeRefuseMaisReunionsSuccessivesAcceptees() {
        Reunion existante = planifiee(20L, DEMAIN);
        when(reunions.planifieesEntre(any(), any(), any())).thenReturn(List.of(existante));

        refuse(Regle.CRENEAU_OCCUPE,
            () -> service.planifierReunion(1L, form(DEMAIN.plusMinutes(29), "B12", null), PROF));
        service.planifierReunion(1L, form(DEMAIN.plusMinutes(30), "B12", null), PROF);
        // Une réunion ne se gêne pas elle-même quand on la décale
        service.modifierReunion(20L, form(DEMAIN.plusMinutes(10), "B12", null), PROF);
        assertThat(existante.getDateHeure()).isEqualTo(DEMAIN.plusMinutes(10));
    }

    @Test
    void compteRenduApresLaReunionSeulement() {
        planifiee(20L, DEMAIN);
        Reunion passee = planifiee(22L, MAINTENANT.minusDays(1));

        refuse(Regle.DATE_INVALIDE, () -> service.enregistrerCompteRendu(20L, "Texte", PROF));
        refuse(Regle.DONNEE_INVALIDE, () -> service.enregistrerCompteRendu(22L, " ", PROF));
        service.enregistrerCompteRendu(22L, "Tout est clair", PROF);

        assertThat(passee.getStatut()).isEqualTo(StatutReunion.TENUE);
        refuse(Regle.STATUT_INCOMPATIBLE, () -> service.annulerReunion(22L, PROF));
    }

    @Test
    void reunionAnnuleeNonModifiable() {
        Reunion reunion = planifiee(20L, DEMAIN);

        service.annulerReunion(20L, PROF);

        assertThat(reunion.getStatut()).isEqualTo(StatutReunion.ANNULEE);
        refuse(Regle.STATUT_INCOMPATIBLE,
            () -> service.modifierReunion(20L, form(DEMAIN, "B12", null), PROF));
    }

    // Demandes de l'étudiant

    @Test
    void demandeCreeeSansDate() {
        ReunionDTO demande = service.demanderReunion(new DemandeReunionRequest("Question", null, null), ETUDIANT);

        assertThat(demande.statut()).isEqualTo(StatutReunion.DEMANDEE);
        assertThat(demande.dateHeure()).isNull();
        assertThat(demande.dateDemande()).isEqualTo(MAINTENANT);
    }

    @Test
    void demandeInvalideRefusee() {
        refuse(Regle.DONNEE_INVALIDE,
            () -> service.demanderReunion(new DemandeReunionRequest(" ", null, null), ETUDIANT));
        refuse(Regle.DATE_INVALIDE,
            () -> service.demanderReunion(new DemandeReunionRequest("Question", null, MAINTENANT), ETUDIANT));
        refuse(Regle.STATUT_INCOMPATIBLE,
            () -> service.demanderReunion(new DemandeReunionRequest("Question", null, null), "autre@iit.tn"));
        when(reunions.existsByStageIdAndStatut(1L, StatutReunion.DEMANDEE)).thenReturn(true);
        refuse(Regle.DEMANDE_DEJA_EN_ATTENTE,
            () -> service.demanderReunion(new DemandeReunionRequest("Question", null, null), ETUDIANT));
    }

    @Test
    void demandeAccepteeUneSeuleFois() {
        Reunion demande = demandee(21L);

        refuse(Regle.DATE_INVALIDE, () -> service.accepterDemande(21L, MAINTENANT, "B12", null, PROF));
        service.accepterDemande(21L, DEMAIN, "B12", null, PROF);

        assertThat(demande.getStatut()).isEqualTo(StatutReunion.PLANIFIEE);
        assertThat(demande.getDateHeure()).isEqualTo(DEMAIN);
        refuse(Regle.DEMANDE_DEJA_TRAITEE, () -> service.accepterDemande(21L, DEMAIN, "B12", null, PROF));
        refuse(Regle.DEMANDE_DEJA_TRAITEE, () -> service.refuserDemande(21L, "Motif", PROF));
    }

    @Test
    void demandeRefuseeAvecUnMotif() {
        Reunion demande = demandee(21L);

        refuse(Regle.DONNEE_INVALIDE, () -> service.refuserDemande(21L, null, PROF));
        service.refuserDemande(21L, "Indisponible", PROF);

        assertThat(demande.getStatut()).isEqualTo(StatutReunion.REFUSEE);
        assertThat(demande.getMotifRefus()).isEqualTo("Indisponible");
    }
}
