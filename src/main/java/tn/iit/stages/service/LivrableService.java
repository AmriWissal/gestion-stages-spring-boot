package tn.iit.stages.service;

import tn.iit.stages.dto.request.LivrableRequest;
import tn.iit.stages.dto.response.LivrableDTO;

/** Livrables de l'étudiant connecté, sur son stage en cours. */
public interface LivrableService {

    LivrableDTO ajouter(LivrableRequest livrable, String emailEtudiant);

    LivrableDTO modifier(Long livrableId, LivrableRequest livrable, String emailEtudiant);

    /** Supprime le livrable et son historique d'avancement. */
    void supprimer(Long livrableId, String emailEtudiant);
}
