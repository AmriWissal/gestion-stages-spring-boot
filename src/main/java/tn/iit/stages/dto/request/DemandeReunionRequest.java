package tn.iit.stages.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

/** Demande de réunion envoyée par l'étudiant. Le créneau souhaité est facultatif. */
@Schema(description = "Demande de réunion envoyée par l'étudiant à son encadrant")
public record DemandeReunionRequest(
    @Schema(description = "Objet ou motif de la réunion",
        example = "Point d'avancement sur la conception UML")
    @NotBlank(message = "L'objet de la réunion est obligatoire.")
    @Size(max = 255, message = "L'objet ne doit pas dépasser 255 caractères.")
    String objet,

    @Schema(description = "Ordre du jour ou précisions complémentaires",
        example = "Revue des diagrammes de séquence et des questions bloquantes.", nullable = true)
    @Size(max = 4000, message = "L'ordre du jour ne doit pas dépasser 4000 caractères.")
    String ordreDuJour,

    @Schema(description = "Créneau souhaité (facultatif, doit être dans le futur)",
        example = "2027-03-25T14:00:00", nullable = true)
    LocalDateTime creneauSouhaite) {
}
