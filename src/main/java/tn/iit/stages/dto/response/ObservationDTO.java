package tn.iit.stages.dto.response;

import java.time.LocalDateTime;
import tn.iit.stages.model.enums.TypeObservation;

/** Observation ou recommandation de l'encadrant. */
public record ObservationDTO(
    Long id,
    TypeObservation type,
    String contenu,
    String auteur,
    LocalDateTime dateCreation) {
}
