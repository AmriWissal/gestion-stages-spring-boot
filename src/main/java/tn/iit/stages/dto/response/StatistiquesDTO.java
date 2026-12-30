package tn.iit.stages.dto.response;

import java.math.BigDecimal;
import java.util.List;

/** Indicateurs du tableau de bord. Le taux est nul quand il n'y a aucune étape. */
public record StatistiquesDTO(
    long totalStages,
    BigDecimal tauxEtapesValidees,
    long etudiantsSansStage,
    long reunionsDuMois,
    List<NombreParLibelle> parStatut,
    List<NombreParLibelle> parEntreprise,
    List<NombreParLibelle> parEncadrant) {
}
