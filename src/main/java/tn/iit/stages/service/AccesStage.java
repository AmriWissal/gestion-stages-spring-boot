package tn.iit.stages.service;

import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tn.iit.stages.exception.AccesRefuseException;
import tn.iit.stages.exception.Regle;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.model.entity.Emails;
import tn.iit.stages.model.entity.Stage;
import tn.iit.stages.repository.StageRepository;

/**
 * Charge un stage après avoir vérifié que l'utilisateur connecté peut y agir.
 * Les méthodes « verrouiller » précèdent une écriture et demandent une transaction.
 */
@Component
@RequiredArgsConstructor
public class AccesStage {

    private final StageRepository stages;

    public Stage lirePourEncadrant(Long stageId, String emailEncadrant) {
        return exigerEncadrant(stages.findById(stageId), emailEncadrant);
    }

    public Stage verrouillerPourEncadrant(Long stageId, String emailEncadrant) {
        return exigerEncadrant(stages.verrouiller(stageId), emailEncadrant);
    }

    /** Vérifie que le stage est celui de l'étudiant et qu'il est en cours. */
    public Stage verrouillerPourEtudiant(Long stageId, String emailEtudiant) {
        Stage stage = stages.verrouiller(stageId).orElseThrow(AccesStage::introuvable);
        if (!stage.appartientA(emailEtudiant)) {
            throw new AccesRefuseException("Ce stage n'est pas le vôtre.");
        }
        stage.exigerEnCours();
        return stage;
    }

    /** Retrouve le stage en cours de l'étudiant à partir de son compte. */
    public Stage verrouillerStageEnCours(String emailEtudiant) {
        Long stageId = stages.trouverIdEnCours(Emails.normaliser(emailEtudiant))
            .orElseThrow(() -> new RegleMetierException(Regle.STATUT_INCOMPATIBLE,
                "Vous n'avez pas de stage en cours."));
        return verrouillerPourEtudiant(stageId, emailEtudiant);
    }

    private static Stage exigerEncadrant(Optional<Stage> trouve, String email) {
        Stage stage = trouve.orElseThrow(AccesStage::introuvable);
        if (!stage.estEncadrePar(email)) {
            throw new AccesRefuseException("Vous n'encadrez pas ce stage.");
        }
        return stage;
    }

    private static RessourceIntrouvableException introuvable() {
        return new RessourceIntrouvableException("Stage introuvable.");
    }
}
