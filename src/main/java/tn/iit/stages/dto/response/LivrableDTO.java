package tn.iit.stages.dto.response;

import java.time.LocalDateTime;
import java.util.List;

/** Livrable avec son historique d'avancement. */
public record LivrableDTO(
    Long id,
    String titre,
    String url,
    String description,
    LocalDateTime dateDepot,
    Long etapeId,
    int pourcentageCourant,
    List<AvancementDTO> avancements) {
}
