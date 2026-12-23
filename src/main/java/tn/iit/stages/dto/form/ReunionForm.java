package tn.iit.stages.dto.form;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

/** Saisie d'une réunion par l'encadrant. Un lieu ou un lien de visioconférence est nécessaire. */
public record ReunionForm(
    @NotBlank @Size(max = 255) String objet,
    @Size(max = 4000) String ordreDuJour,
    @NotNull LocalDateTime dateHeure,
    @Min(1) @Max(1440) int dureeMinutes,
    @Size(max = 255) String lieu,
    @Size(max = 2048) String lienVisio) {
}
