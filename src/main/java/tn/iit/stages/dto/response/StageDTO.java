package tn.iit.stages.dto.response;

import java.time.LocalDate;
import tn.iit.stages.model.enums.StatutStage;

/** Résumé d'un stage. Les champs de l'encadrant sont nuls avant son affectation. */
public record StageDTO(
    Long id,
    String sujet,
    String description,
    LocalDate dateDebut,
    LocalDate dateFin,
    StatutStage statut,
    int tauxAvancement,
    String etudiant,
    String matricule,
    String emailEtudiant,
    String entreprise,
    String tuteur,
    String encadrant,
    String emailEncadrant) {
}
