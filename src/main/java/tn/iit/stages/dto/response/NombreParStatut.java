package tn.iit.stages.dto.response;

import tn.iit.stages.model.enums.StatutStage;

/** Nombre de stages pour un statut. */
public record NombreParStatut(StatutStage statut, long nombre) {
}
