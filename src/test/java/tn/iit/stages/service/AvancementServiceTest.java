package tn.iit.stages.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
import static tn.iit.stages.Jeu.ETUDIANT;
import static tn.iit.stages.Jeu.HORLOGE;
import static tn.iit.stages.Jeu.MAINTENANT;
import static tn.iit.stages.Jeu.avecId;
import static tn.iit.stages.Jeu.refuse;
import static tn.iit.stages.Jeu.stageEnCours;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.iit.stages.dto.request.AvancementRequest;
import tn.iit.stages.exception.AccesRefuseException;
import tn.iit.stages.exception.Regle;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.mapper.SuiviMapper;
import tn.iit.stages.model.entity.Livrable;
import tn.iit.stages.model.entity.Stage;
import tn.iit.stages.model.enums.StatutEtape;
import tn.iit.stages.repository.EtapeStageRepository;
import tn.iit.stages.repository.LivrableRepository;
import tn.iit.stages.repository.StageRepository;
import tn.iit.stages.service.impl.AvancementServiceImpl;

/** Règles des déclarations de l'étudiant. */
@ExtendWith(MockitoExtension.class)
class AvancementServiceTest {

    @Mock StageRepository stages;
    @Mock LivrableRepository livrables;
    @Mock EtapeStageRepository etapes;
    Stage stage;
    Livrable livrable;
    AvancementService service;

    @BeforeEach
    void preparer() {
        stage = stageEnCours();
        livrable = avecId(new Livrable(stage, MAINTENANT), 30L);
        service = new AvancementServiceImpl(new AccesStage(stages), livrables, etapes, new SuiviMapper(), HORLOGE);
        lenient().when(stages.verrouiller(1L)).thenReturn(Optional.of(stage));
        lenient().when(livrables.trouverStageId(30L)).thenReturn(Optional.of(1L));
        lenient().when(livrables.findById(30L)).thenReturn(Optional.of(livrable));
        lenient().when(etapes.trouverStageId(11L)).thenReturn(Optional.of(1L));
        lenient().when(etapes.findById(11L)).thenReturn(Optional.of(stage.getEtapes().getFirst()));
    }

    private void declarer(Integer pourcentage, String commentaire) {
        service.declarer(30L, new AvancementRequest(pourcentage, commentaire, null), ETUDIANT);
    }

    @Test
    void pourcentageCroissantDansLHistorique() {
        declarer(30, "Début");
        declarer(60, "Suite");

        assertThat(livrable.getPourcentageCourant()).isEqualTo(60);
        assertThat(livrable.getAvancements()).hasSize(2);
        refuse(Regle.DONNEE_INVALIDE, () -> declarer(59, "Recul"));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 101})
    void pourcentageHorsLimitesRefuse(int pourcentage) {
        refuse(Regle.DONNEE_INVALIDE, () -> declarer(pourcentage, "Texte"));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 100})
    void pourcentagesLimitesAcceptes(int pourcentage) {
        declarer(pourcentage, "Texte");
        assertThat(livrable.getAvancements().getFirst().estComplet()).isEqualTo(pourcentage == 100);
    }

    @Test
    void champsObligatoires() {
        refuse(Regle.DONNEE_INVALIDE, () -> declarer(null, "Texte"));
        refuse(Regle.DONNEE_INVALIDE, () -> declarer(10, " "));
    }

    @Test
    void etapeDeclareeUneSeuleFois() {
        assertThat(service.declarerEtape(11L, ETUDIANT).statut()).isEqualTo(StatutEtape.DECLAREE);
        refuse(Regle.STATUT_INCOMPATIBLE, () -> service.declarerEtape(11L, ETUDIANT));
    }

    @Test
    void stageDUnAutreEtudiantRefuse() {
        assertThatThrownBy(() -> service.declarerEtape(11L, "omar@iit.tn")).isInstanceOf(AccesRefuseException.class);
        assertThatThrownBy(() -> service.declarer(30L, new AvancementRequest(10, "Texte", null), "omar@iit.tn"))
            .isInstanceOf(AccesRefuseException.class);
    }

    @Test
    void stageAnnuleOuDossierInconnuRefuse() {
        assertThatThrownBy(() -> service.declarerEtape(99L, ETUDIANT))
            .isInstanceOf(RessourceIntrouvableException.class);
        stage.annuler();
        refuse(Regle.STATUT_INCOMPATIBLE, () -> declarer(10, "Texte"));
    }
}
