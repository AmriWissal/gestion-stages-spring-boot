package tn.iit.stages.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Livrable déposé par l'étudiant. L'étape justifiée est facultative. */
public record LivrableRequest(
    @NotBlank @Size(max = 255) String titre,
    @NotBlank @Size(max = 2048) String url,
    @Size(max = 4000) String description,
    Long etapeId) {
}
