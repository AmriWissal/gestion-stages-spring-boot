package tn.iit.stages.dto.response;

import java.util.List;

/** Dossier complet d'un stage. */
public record StageDetailDTO(
    StageDTO stage,
    List<EtapeDTO> etapes,
    List<ReunionDTO> reunions,
    List<ObservationDTO> observations,
    List<LivrableDTO> livrables) {
}
