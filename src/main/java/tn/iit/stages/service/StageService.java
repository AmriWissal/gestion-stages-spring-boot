package tn.iit.stages.service;

import java.util.List;
import tn.iit.stages.dto.form.StageForm;
import tn.iit.stages.dto.response.EtudiantDTO;
import tn.iit.stages.dto.response.StageDTO;
import tn.iit.stages.dto.response.StageDetailDTO;
import tn.iit.stages.dto.response.StageEtudiantResponse;
import tn.iit.stages.model.enums.StatutStage;

/** Création des stages, affectation des encadrants et consultation des dossiers. */
public interface StageService {

    /** Liste les stages. Un filtre nul est ignoré. */
    List<StageDTO> lister(StatutStage statut, Long entrepriseId, Long encadrantId);

    /** Stages encadrés par l'enseignant connecté. */
    List<StageDTO> listerPourEncadrant(String emailEncadrant);

    /** Dossier complet, réservé à l'encadrant du stage. */
    StageDetailDTO consulterPourEncadrant(Long stageId, String emailEncadrant);

    /** Dossier du stage actif de l'étudiant connecté ou, à défaut, du plus récent. */
    StageDetailDTO consulterPourEtudiant(String emailEtudiant);

    /** Synthèse du stage actif (ou plus récent) de l'étudiant connecté pour l'API REST. */
    StageEtudiantResponse consulterStagePourEtudiant(String emailEtudiant);

    /** Étudiants à qui l'on peut créer un stage. */
    List<EtudiantDTO> etudiantsDisponibles();

    /** Crée le stage avec ses étapes par défaut. */
    StageDTO creer(StageForm form);

    StageDTO modifier(Long stageId, StageForm form);

    /** Affecte ou change l'encadrant. La première affectation démarre le stage. */
    StageDTO affecterEncadrant(Long stageId, Long enseignantId);

    void annuler(Long stageId);
}
