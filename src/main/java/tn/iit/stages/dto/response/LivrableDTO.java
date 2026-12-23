package tn.iit.stages.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;

/** Livrable avec son historique d'avancement. */
@Schema(description = "Livrable déposé par l'étudiant et son historique d'avancement")
public record LivrableDTO(
    @Schema(description = "Identifiant technique du livrable", example = "3")
    Long id,
    @Schema(description = "Titre du livrable", example = "Rapport intermédiaire")
    String titre,
    @Schema(description = "Lien web http(s) vers le livrable",
        example = "https://drive.google.com/file/d/exemple/view")
    String url,
    @Schema(description = "Description du contenu", nullable = true)
    String description,
    @Schema(description = "Date et heure de dépôt", example = "2027-03-12T10:00:00")
    LocalDateTime dateDepot,
    @Schema(description = "Identifiant de l'étape justifiée (facultatif)", example = "10", nullable = true)
    Long etapeId,
    @Schema(description = "Dernier pourcentage d'avancement déclaré (0 à 100)", example = "60")
    int pourcentageCourant,
    @Schema(description = "Historique chronologique des déclarations d'avancement")
    List<AvancementDTO> avancements) {
}
