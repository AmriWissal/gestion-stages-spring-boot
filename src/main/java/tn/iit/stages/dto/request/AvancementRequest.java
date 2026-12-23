package tn.iit.stages.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Avancement déclaré par l'étudiant sur un livrable. */
@Schema(description = "Déclaration d'avancement sur un livrable")
public record AvancementRequest(
    @Schema(description = "Pourcentage d'avancement (0 à 100, non décroissant)", example = "60")
    @NotNull(message = "Le pourcentage est obligatoire.")
    @Min(value = 0, message = "Le pourcentage doit être supérieur ou égal à 0.")
    @Max(value = 100, message = "Le pourcentage doit être inférieur ou égal à 100.")
    Integer pourcentage,

    @Schema(description = "Description des travaux réalisés",
        example = "Implémentation de l'API REST et des tests MockMvc.")
    @NotBlank(message = "Le commentaire est obligatoire.")
    @Size(max = 4000, message = "Le commentaire ne doit pas dépasser 4000 caractères.")
    String commentaire,

    @Schema(description = "Difficultés éventuelles rencontrées",
        example = "Ajustement de la gestion CSRF pour fetch().", nullable = true)
    @Size(max = 4000, message = "Les difficultés ne doivent pas dépasser 4000 caractères.")
    String difficultes) {
}
