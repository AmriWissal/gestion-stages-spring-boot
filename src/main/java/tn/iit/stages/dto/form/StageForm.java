package tn.iit.stages.dto.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Saisie d'un stage par l'administrateur. */
public record StageForm(
    @NotNull Long etudiantId,
    @NotNull Long entrepriseId,
    @NotBlank @Size(max = 255) String sujet,
    @Size(max = 4000) String description,
    @NotNull LocalDate dateDebut,
    @NotNull LocalDate dateFin) {
}
