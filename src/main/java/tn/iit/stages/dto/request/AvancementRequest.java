package tn.iit.stages.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Avancement déclaré par l'étudiant sur un livrable. */
public record AvancementRequest(
    @NotNull @Min(0) @Max(100) Integer pourcentage,
    @NotBlank @Size(max = 4000) String commentaire,
    @Size(max = 4000) String difficultes) {
}
