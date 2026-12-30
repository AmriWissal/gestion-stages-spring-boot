package tn.iit.stages.controller.web.adapter;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tn.iit.stages.controller.web.admin.StatistiquesVue;
import tn.iit.stages.dto.response.NombreParLibelle;
import tn.iit.stages.dto.response.StatistiquesDTO;
import tn.iit.stages.service.StatistiqueService;

/** Relie le tableau de bord à {@link StatistiqueService}. */
@Component
@RequiredArgsConstructor
public class StatistiquesAdapter implements StatistiquesVue {

    private final StatistiqueService service;

    @Override
    public Tableau consulter() {
        StatistiquesDTO dto = service.consulter();
        return new Tableau(dto.totalStages(), dto.tauxEtapesValidees(), dto.etudiantsSansStage(),
            dto.reunionsDuMois(), versLignes(dto.parStatut()), versLignes(dto.parEntreprise()),
            versLignes(dto.parEncadrant()));
    }

    private static List<Ligne> versLignes(List<NombreParLibelle> repartition) {
        return repartition.stream().map(ligne -> new Ligne(ligne.libelle(), ligne.nombre())).toList();
    }
}
