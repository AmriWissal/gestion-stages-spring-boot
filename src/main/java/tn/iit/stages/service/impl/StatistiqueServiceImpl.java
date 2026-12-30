package tn.iit.stages.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.dto.response.EtapesValidees;
import tn.iit.stages.dto.response.NombreParLibelle;
import tn.iit.stages.dto.response.NombreParStatut;
import tn.iit.stages.dto.response.StatistiquesDTO;
import tn.iit.stages.model.enums.StatutStage;
import tn.iit.stages.repository.EtapeStageRepository;
import tn.iit.stages.repository.EtudiantRepository;
import tn.iit.stages.repository.ReunionRepository;
import tn.iit.stages.repository.StageRepository;
import tn.iit.stages.service.StatistiqueService;

/** Calcule chaque indicateur avec une seule requête agrégée. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StatistiqueServiceImpl implements StatistiqueService {

    /** Un étudiant dont le stage est terminé n'est pas « sans stage », contrairement à un stage annulé. */
    private static final List<StatutStage> STAGES_COMPTES =
        List.of(StatutStage.EN_ATTENTE_AFFECTATION, StatutStage.EN_COURS, StatutStage.TERMINE);

    private final StageRepository stages;
    private final EtapeStageRepository etapes;
    private final EtudiantRepository etudiants;
    private final ReunionRepository reunions;
    private final Clock horloge;

    @Override
    public StatistiquesDTO consulter() {
        List<NombreParLibelle> parStatut = repartirParStatut();
        long total = parStatut.stream().mapToLong(NombreParLibelle::nombre).sum();
        return new StatistiquesDTO(
            total,
            calculerTaux(etapes.compterValidees()),
            etudiants.compterSansStage(STAGES_COMPTES),
            compterReunionsDuMois(),
            parStatut,
            stages.compterParEntreprise(),
            stages.compterParEncadrant());
    }

    /** Donne une ligne à chaque statut : la requête ne renvoie pas ceux qui n'ont aucun stage. */
    private List<NombreParLibelle> repartirParStatut() {
        Map<StatutStage, Long> nombres = stages.compterParStatut().stream()
            .collect(Collectors.toMap(NombreParStatut::statut, NombreParStatut::nombre));
        return Arrays.stream(StatutStage.values())
            .map(statut -> new NombreParLibelle(statut.getLibelle(), nombres.getOrDefault(statut, 0L)))
            .toList();
    }

    private long compterReunionsDuMois() {
        YearMonth mois = YearMonth.now(horloge);
        return reunions.compterEntre(mois.atDay(1).atStartOfDay(), mois.plusMonths(1).atDay(1).atStartOfDay());
    }

    /** Pourcentage arrondi à une décimale, ou null s'il n'y a aucune étape. */
    private static BigDecimal calculerTaux(EtapesValidees etapes) {
        if (etapes.total() == 0) {
            return null;
        }
        return BigDecimal.valueOf(etapes.validees() * 100)
            .divide(BigDecimal.valueOf(etapes.total()), 1, RoundingMode.HALF_UP);
    }
}
