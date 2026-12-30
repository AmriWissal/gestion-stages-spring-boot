package tn.iit.stages.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;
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
import tn.iit.stages.dto.request.LivrableRequest;
import tn.iit.stages.dto.response.LivrableDTO;
import tn.iit.stages.exception.AccesRefuseException;
import tn.iit.stages.exception.Regle;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.mapper.SuiviMapper;
import tn.iit.stages.model.entity.Livrable;
import tn.iit.stages.model.entity.Stage;
import tn.iit.stages.repository.LivrableRepository;
import tn.iit.stages.repository.StageRepository;
import tn.iit.stages.service.impl.LivrableServiceImpl;

/** Règles des livrables déposés par l'étudiant. */
@ExtendWith(MockitoExtension.class)
class LivrableServiceTest {

    private static final String LIEN = "https://documents.example/rapport";

    @Mock StageRepository stages;
    @Mock LivrableRepository livrables;
    Stage stage;
    LivrableService service;

    @BeforeEach
    void preparer() {
        stage = stageEnCours();
        service = new LivrableServiceImpl(new AccesStage(stages), livrables, new SuiviMapper(), HORLOGE);
        lenient().when(stages.trouverIdEnCours(ETUDIANT)).thenReturn(Optional.of(1L));
        lenient().when(stages.verrouiller(1L)).thenReturn(Optional.of(stage));
        lenient().when(livrables.save(any())).thenAnswer(appel -> appel.getArgument(0));
    }

    private Livrable enBase() {
        Livrable livrable = avecId(new Livrable(stage, MAINTENANT), 30L);
        when(livrables.trouverStageId(30L)).thenReturn(Optional.of(1L));
        lenient().when(livrables.findById(30L)).thenReturn(Optional.of(livrable));
        return livrable;
    }

    @Test
    void depotLieAUneEtape() {
        LivrableDTO depose = service.ajouter(new LivrableRequest(" Rapport ", LIEN, "", 11L), ETUDIANT);

        assertThat(depose.titre()).isEqualTo("Rapport");
        assertThat(depose.etapeId()).isEqualTo(11L);
        assertThat(depose.dateDepot()).isEqualTo(MAINTENANT);
        assertThat(depose.pourcentageCourant()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "rapport.pdf", "ftp://serveur/rapport", "javascript:alert(1)", "https://", "a b"})
    void lienInvalideRefuse(String lien) {
        refuse(Regle.DONNEE_INVALIDE,
            () -> service.ajouter(new LivrableRequest("Rapport", lien, null, null), ETUDIANT));
    }

    @Test
    void titreObligatoireEtEtapeDuMemeStage() {
        refuse(Regle.DONNEE_INVALIDE, () -> service.ajouter(new LivrableRequest(" ", LIEN, null, null), ETUDIANT));
        assertThatThrownBy(() -> service.ajouter(new LivrableRequest("Rapport", LIEN, null, 99L), ETUDIANT))
            .isInstanceOf(RessourceIntrouvableException.class);
    }

    @Test
    void modificationPuisSuppression() {
        Livrable livrable = enBase();

        service.modifier(30L, new LivrableRequest("Version 2", LIEN, null, null), ETUDIANT);
        assertThat(livrable.getTitre()).isEqualTo("Version 2");

        service.supprimer(30L, ETUDIANT);
        assertThat(stage.getLivrables()).isEmpty();
    }

    @Test
    void autreEtudiantOuStageAnnuleRefuse() {
        enBase();
        assertThatThrownBy(() -> service.supprimer(30L, "omar@iit.tn")).isInstanceOf(AccesRefuseException.class);
        stage.annuler();
        refuse(Regle.STATUT_INCOMPATIBLE, () -> service.supprimer(30L, ETUDIANT));
    }
}
