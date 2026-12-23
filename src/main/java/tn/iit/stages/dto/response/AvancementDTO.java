package tn.iit.stages.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

/** Déclaration d'avancement sur un livrable. */
@Schema(description = "Déclaration d'avancement enregistrée sur un livrable")
public record AvancementDTO(
    @Schema(description = "Identifiant technique de la déclaration", example = "15")
    Long id,
    @Schema(description = "Pourcentage d'avancement déclaré (0 à 100)", example = "60")
    int pourcentage,
    @Schema(description = "Commentaire décrivant les travaux réalisés",
        example = "Implémentation de l'API REST et des tests MockMvc.")
    String commentaire,
    @Schema(description = "Difficultés rencontrées", nullable = true)
    String difficultes,
    @Schema(description = "Date et heure de la déclaration", example = "2027-03-18T11:15:00")
    LocalDateTime dateDeclaration) {
}
