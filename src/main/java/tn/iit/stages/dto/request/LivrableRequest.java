package tn.iit.stages.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Livrable déposé par l'étudiant. L'étape justifiée est facultative. */
@Schema(description = "Dépôt ou mise à jour d'un livrable")
public record LivrableRequest(
    @Schema(description = "Titre du livrable", example = "Rapport intermédiaire")
    @NotBlank(message = "Le titre est obligatoire.")
    @Size(max = 255, message = "Le titre ne doit pas dépasser 255 caractères.")
    String titre,

    @Schema(description = "Lien web http(s) vers le livrable",
        example = "https://drive.google.com/file/d/exemple/view")
    @NotBlank(message = "Le lien est obligatoire.")
    @Size(max = 2048, message = "Le lien ne doit pas dépasser 2048 caractères.")
    @Pattern(regexp = "^(?i)https?://\\S+$",
        message = "Le lien doit être une URL HTTP ou HTTPS valide.")
    String url,

    @Schema(description = "Description du contenu du livrable",
        example = "Version 1 incluant la conception UML.", nullable = true)
    @Size(max = 4000, message = "La description ne doit pas dépasser 4000 caractères.")
    String description,

    @Schema(description = "Identifiant facultatif de l'étape justifiée (du même stage)",
        example = "10", nullable = true)
    Long etapeId) {
}
