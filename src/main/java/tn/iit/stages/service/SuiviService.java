package tn.iit.stages.service;

import java.time.LocalDateTime;
import java.util.List;
import tn.iit.stages.dto.form.ReunionForm;
import tn.iit.stages.dto.request.DemandeReunionRequest;
import tn.iit.stages.dto.response.ObservationDTO;
import tn.iit.stages.dto.response.ReunionDTO;
import tn.iit.stages.model.enums.TypeObservation;

/** Suivi d'un stage : étapes, observations et réunions. L'e-mail est celui de l'utilisateur connecté. */
public interface SuiviService {

    // Étapes

    /** Donne le stage d'une étape, si l'enseignant en est l'encadrant. */
    Long trouverStageDeLEtape(Long etapeId, String emailEncadrant);

    /** Valide l'étape, dans l'ordre. La dernière validation termine le stage. */
    void validerEtape(Long etapeId, String emailEncadrant);

    void rejeterEtape(Long etapeId, String motif, String emailEncadrant);

    // Observations

    ObservationDTO ajouterObservation(Long stageId, TypeObservation type, String contenu, String emailEncadrant);

    // Réunions planifiées par l'encadrant

    /** Réunions planifiées, tenues ou annulées. Les demandes n'y figurent pas. */
    List<ReunionDTO> listerReunions(Long stageId, String emailEncadrant);

    ReunionDTO planifierReunion(Long stageId, ReunionForm form, String emailEncadrant);

    ReunionDTO modifierReunion(Long reunionId, ReunionForm form, String emailEncadrant);

    void annulerReunion(Long reunionId, String emailEncadrant);

    void enregistrerCompteRendu(Long reunionId, String compteRendu, String emailEncadrant);

    // Réunions demandées par l'étudiant

    /** Une seule demande peut être en attente à la fois. */
    ReunionDTO demanderReunion(DemandeReunionRequest demande, String emailEtudiant);

    List<ReunionDTO> listerDemandesEnAttente(String emailEncadrant);

    ReunionDTO accepterDemande(Long reunionId, LocalDateTime dateHeure, String lieu, String lienVisio,
        String emailEncadrant);

    void refuserDemande(Long reunionId, String motif, String emailEncadrant);
}
