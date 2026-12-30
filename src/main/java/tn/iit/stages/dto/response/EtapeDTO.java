package tn.iit.stages.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.LocalDateTime;
import tn.iit.stages.model.enums.StatutEtape;

/** Étape de progression d'un stage. */
@Schema(description = "Étape de progression d'un stage")
public record EtapeDTO(
    @Schema(description = "Identifiant technique de l'étape", example = "10")
    Long id,
    @Schema(description = "Rang d'affichage de l'étape (à partir de 1)", example = "1")
    int ordre,
    @Schema(description = "Intitulé de l'étape", example = "Cadrage du sujet")
    String libelle,
    @Schema(description = "Description de l'étape", nullable = true)
    String description,
    @Schema(description = "Date d'échéance prévue", example = "2027-03-01", nullable = true)
    LocalDate dateEcheance,
    @Schema(description = "Statut de l'étape", example = "VALIDEE")
    StatutEtape statut,
    @Schema(description = "Date et heure de validation par l'encadrant", nullable = true)
    LocalDateTime dateValidation,
    @Schema(description = "Motif du rejet si l'étape a été rejetée", nullable = true)
    String motifRejet) {
}
