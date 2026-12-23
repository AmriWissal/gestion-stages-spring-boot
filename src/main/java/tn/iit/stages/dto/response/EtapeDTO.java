package tn.iit.stages.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import tn.iit.stages.model.enums.StatutEtape;

/** Étape de progression d'un stage. */
public record EtapeDTO(
    Long id,
    int ordre,
    String libelle,
    String description,
    LocalDate dateEcheance,
    StatutEtape statut,
    LocalDateTime dateValidation,
    String motifRejet) {
}
