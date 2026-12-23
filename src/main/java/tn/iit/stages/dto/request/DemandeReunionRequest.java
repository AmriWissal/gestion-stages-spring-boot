package tn.iit.stages.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

/** Demande de réunion envoyée par l'étudiant. Le créneau souhaité est facultatif. */
public record DemandeReunionRequest(
    @NotBlank @Size(max = 255) String objet,
    @Size(max = 4000) String ordreDuJour,
    LocalDateTime creneauSouhaite) {
}
