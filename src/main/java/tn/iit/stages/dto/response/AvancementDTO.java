package tn.iit.stages.dto.response;

import java.time.LocalDateTime;

/** Déclaration d'avancement sur un livrable. */
public record AvancementDTO(
    Long id,
    int pourcentage,
    String commentaire,
    String difficultes,
    LocalDateTime dateDeclaration) {
}
