package tn.iit.stages.service;

import tn.iit.stages.dto.request.AvancementRequest;
import tn.iit.stages.dto.response.AvancementDTO;
import tn.iit.stages.dto.response.EtapeDTO;

/** Déclarations de l'étudiant connecté sur son stage en cours. */
public interface AvancementService {

    /** Déclare l'avancement d'un livrable. Le pourcentage ne peut pas diminuer. */
    AvancementDTO declarer(Long livrableId, AvancementRequest avancement, String emailEtudiant);

    /** Signale à l'encadrant qu'une étape est prête à être validée. */
    EtapeDTO declarerEtape(Long etapeId, String emailEtudiant);
}
