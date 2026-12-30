package tn.iit.stages.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static tn.iit.stages.Jeu.AUTRE_PROF;
import static tn.iit.stages.Jeu.ETUDIANT;
import static tn.iit.stages.Jeu.MAINTENANT;
import static tn.iit.stages.Jeu.PROF;
import static tn.iit.stages.Jeu.avecId;
import static tn.iit.stages.Jeu.enseignant;
import static tn.iit.stages.Jeu.entreprise;
import static tn.iit.stages.Jeu.etudiant;
import static tn.iit.stages.Jeu.refuse;
import static tn.iit.stages.Jeu.stage;
import static tn.iit.stages.Jeu.stageEnCours;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.iit.stages.dto.form.StageForm;
import tn.iit.stages.dto.response.StageDTO;
import tn.iit.stages.exception.AccesRefuseException;
import tn.iit.stages.exception.Regle;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.mapper.EtudiantMapper;
import tn.iit.stages.mapper.StageMapper;
import tn.iit.stages.mapper.SuiviMapper;
import tn.iit.stages.model.entity.EtapeStage;
import tn.iit.stages.model.entity.Reunion;
import tn.iit.stages.model.entity.Stage;
import tn.iit.stages.model.enums.StatutReunion;
import tn.iit.stages.model.enums.StatutStage;
import tn.iit.stages.repository.EnseignantRepository;
import tn.iit.stages.repository.EntrepriseRepository;
import tn.iit.stages.repository.EtudiantRepository;
import tn.iit.stages.repository.StageRepository;
import tn.iit.stages.service.impl.StageServiceImpl;

/** Règles de création, de modification et d'affectation des stages. */
@ExtendWith(MockitoExtension.class)
class StageServiceTest {

    private static final LocalDate DEBUT = LocalDate.of(2027, 2, 1);
    private static final LocalDate FIN = LocalDate.of(2027, 6, 1);

    @Mock StageRepository stages;
    @Mock EtudiantRepository etudiants;
    @Mock EntrepriseRepository entreprises;
    @Mock EnseignantRepository enseignants;
    StageService service;

    @BeforeEach
    void preparer() {
        service = new StageServiceImpl(stages, etudiants, entreprises, enseignants, new AccesStage(stages),
            new StageMapper(new SuiviMapper()), new EtudiantMapper(), 2);
        lenient().when(stages.save(any())).thenAnswer(appel -> appel.getArgument(0));
        lenient().when(etudiants.verrouiller(5L))
            .thenReturn(Optional.of(avecId(etudiant(ETUDIANT, "M1"), 5L)));
        lenient().when(entreprises.findById(7L)).thenReturn(Optional.of(entreprise("alpha")));
    }

    private static StageForm form(Long etudiantId, LocalDate debut, LocalDate fin) {
        return new StageForm(etudiantId, 7L, " Portail ", " ", debut, fin);
    }

    @Test
    void creationAvecLesEtapesParDefaut() {
        StageDTO cree = service.creer(form(5L, DEBUT, FIN));

        assertThat(cree.sujet()).isEqualTo("Portail");
        assertThat(cree.description()).isNull();
        assertThat(cree.statut()).isEqualTo(StatutStage.EN_ATTENTE_AFFECTATION);
        ArgumentCaptor<Stage> stage = ArgumentCaptor.forClass(Stage.class);
        verify(stages).save(stage.capture());
        assertThat(stage.getValue().getEtapes()).hasSize(4).extracting(EtapeStage::getOrdre)
            .containsExactly(1, 2, 3, 4);
        assertThat(stage.getValue().getEtapes().getLast().getDateEcheance()).isEqualTo(FIN);
    }

    @Test
    void unSeulStageActifParEtudiant() {
        when(stages.existsByEtudiantIdAndStatutIn(5L, StatutStage.ACTIFS)).thenReturn(true);

        refuse(Regle.ETUDIANT_DEJA_EN_STAGE, () -> service.creer(form(5L, DEBUT, FIN)));
        verify(stages, never()).save(any());
    }

    @Test
    void dateDeFinApresLeDebut() {
        refuse(Regle.DATE_INVALIDE, () -> service.creer(form(5L, DEBUT, DEBUT)));
        refuse(Regle.DATE_INVALIDE, () -> service.modifier(1L, form(5L, FIN, DEBUT)));
    }

    @Test
    void dossiersInconnusRefuses() {
        assertThatThrownBy(() -> service.creer(form(99L, DEBUT, FIN)))
            .isInstanceOf(RessourceIntrouvableException.class);
        assertThatThrownBy(() -> service.annuler(99L)).isInstanceOf(RessourceIntrouvableException.class);
    }

    @Test
    void modificationDeplaceSeulementLesEcheancesNonValidees() {
        Stage stage = stageEnCours();
        stage.getEtapes().getFirst().declarer();
        stage.getEtapes().getFirst().valider(MAINTENANT);
        when(stages.verrouiller(1L)).thenReturn(Optional.of(stage));

        service.modifier(1L, form(5L, DEBUT, FIN));

        assertThat(stage.getEtapes().getFirst().getDateEcheance()).isNull();
        assertThat(stage.getEtapes().getLast().getDateEcheance()).isEqualTo(FIN);
        refuse(Regle.DONNEE_INVALIDE, () -> service.modifier(1L, form(6L, DEBUT, FIN)));
    }

    @Test
    void premiereAffectationDemarreLeStage() {
        Stage stage = stage(etudiant(ETUDIANT, "M1"), entreprise("alpha"));
        when(stages.verrouiller(1L)).thenReturn(Optional.of(stage));
        when(enseignants.verrouiller(9L)).thenReturn(Optional.of(enseignant(PROF)));
        when(stages.countByEncadrantIdAndStatutInAndIdNot(9L, StatutStage.ACTIFS, 1L)).thenReturn(1L);

        StageDTO affecte = service.affecterEncadrant(1L, 9L);

        assertThat(affecte.statut()).isEqualTo(StatutStage.EN_COURS);
        assertThat(affecte.emailEncadrant()).isEqualTo(PROF);
    }

    @Test
    void encadrantCompletRefuse() {
        when(stages.verrouiller(1L)).thenReturn(Optional.of(stageEnCours()));
        when(enseignants.verrouiller(9L)).thenReturn(Optional.of(enseignant(PROF)));
        when(stages.countByEncadrantIdAndStatutInAndIdNot(9L, StatutStage.ACTIFS, 1L)).thenReturn(2L);

        refuse(Regle.ENCADRANT_COMPLET, () -> service.affecterEncadrant(1L, 9L));
    }

    @Test
    void annulationLibereLAgendaEtNEstPossibleQuUneFois() {
        Stage stage = stageEnCours();
        Reunion reunion = Reunion.planifier(stage, "Point", null, MAINTENANT.plusDays(1), 30, "B12", null);
        when(stages.verrouiller(1L)).thenReturn(Optional.of(stage));

        service.annuler(1L);

        assertThat(stage.getStatut()).isEqualTo(StatutStage.ANNULE);
        assertThat(reunion.getStatut()).isEqualTo(StatutReunion.ANNULEE);
        refuse(Regle.STATUT_INCOMPATIBLE, () -> service.annuler(1L));
    }

    @Test
    void ficheReserveeALEncadrant() {
        when(stages.findById(1L)).thenReturn(Optional.of(stageEnCours()));

        assertThat(service.consulterPourEncadrant(1L, "SAMI@iit.tn").etapes()).hasSize(2);
        assertThatThrownBy(() -> service.consulterPourEncadrant(1L, AUTRE_PROF))
            .isInstanceOf(AccesRefuseException.class);
    }

    @Test
    void etudiantVoitSonStageActifAvantLesAutres() {
        Stage annule = avecId(stageEnCours(), 2L);
        annule.annuler();
        when(stages.findByEtudiantEmailOrderByDateDebutDescIdDesc(ETUDIANT))
            .thenReturn(List.of(annule, stageEnCours()), List.of(annule), List.of());

        assertThat(service.consulterPourEtudiant(ETUDIANT).stage().id()).isEqualTo(1L);
        assertThat(service.consulterPourEtudiant(ETUDIANT).stage().id()).isEqualTo(2L);
        assertThatThrownBy(() -> service.consulterPourEtudiant(ETUDIANT))
            .isInstanceOf(RessourceIntrouvableException.class);
    }

    @Test
    void consulterStagePourEtudiantGereEncadrantNullEtAbsenceDeStage() {
        Stage sansEncadrant = stage(etudiant(ETUDIANT, "M1"), entreprise("alpha"));
        when(stages.findByEtudiantEmailOrderByDateDebutDescIdDesc(ETUDIANT))
            .thenReturn(List.of(sansEncadrant), List.of());

        var resume = service.consulterStagePourEtudiant(" " + ETUDIANT.toUpperCase() + " ");
        assertThat(resume.encadrant()).isNull();
        assertThat(resume.entreprise().raisonSociale()).isEqualTo("alpha");
        assertThatThrownBy(() -> service.consulterStagePourEtudiant(ETUDIANT))
            .isInstanceOf(RessourceIntrouvableException.class)
            .hasMessage("Aucun stage n'est actuellement associé à votre compte.");
    }
}
