package tn.iit.stages.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import tn.iit.stages.model.enums.TypeObservation;

/** Observation ou recommandation de l'encadrant. */
@Schema(description = "Observation ou recommandation pédagogique de l'encadrant")
public record ObservationDTO(
    @Schema(description = "Identifiant technique de l'observation", example = "8")
    Long id,
    @Schema(description = "Nature du retour", example = "RECOMMANDATION")
    TypeObservation type,
    @Schema(description = "Contenu du retour pédagogique",
        example = "Pensez à compléter le diagramme de séquence.")
    String contenu,
    @Schema(description = "Nom complet de l'auteur", example = "Sami Ben Ali", nullable = true)
    String auteur,
    @Schema(description = "Date et heure de création", example = "2027-03-10T14:20:00")
    LocalDateTime dateCreation) {
}
