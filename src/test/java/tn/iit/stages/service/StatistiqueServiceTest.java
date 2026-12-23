package tn.iit.stages.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static tn.iit.stages.Jeu.HORLOGE;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.iit.stages.dto.response.EtapesValidees;
import tn.iit.stages.dto.response.NombreParLibelle;
import tn.iit.stages.dto.response.NombreParStatut;
import tn.iit.stages.dto.response.StatistiquesDTO;
import tn.iit.stages.model.enums.StatutStage;
import tn.iit.stages.repository.EtapeStageRepository;
import tn.iit.stages.repository.EtudiantRepository;
import tn.iit.stages.repository.ReunionRepository;
import tn.iit.stages.repository.StageRepository;
import tn.iit.stages.service.impl.StatistiqueServiceImpl;

/** Calculs du tableau de bord. */
@ExtendWith(MockitoExtension.class)
class StatistiqueServiceTest {

    @Mock StageRepository stages;
    @Mock EtapeStageRepository etapes;
    @Mock EtudiantRepository etudiants;
    @Mock ReunionRepository reunions;

    private StatistiquesDTO consulter(long validees, long total) {
        when(etapes.compterValidees()).thenReturn(new EtapesValidees(validees, total));
        return new StatistiqueServiceImpl(stages, etapes, etudiants, reunions, HORLOGE).consulter();
    }

    @Test
    void indicateursEtStatutsSansStage() {
        when(stages.compterParStatut()).thenReturn(List.of(
            new NombreParStatut(StatutStage.EN_COURS, 3), new NombreParStatut(StatutStage.TERMINE, 1)));
        // Le mois de l'horloge de test : mars 2027
        when(reunions.compterEntre(LocalDateTime.of(2027, 3, 1, 0, 0), LocalDateTime.of(2027, 4, 1, 0, 0)))
            .thenReturn(4L);

        StatistiquesDTO statistiques = consulter(1, 3);

        assertThat(statistiques.totalStages()).isEqualTo(4);
        assertThat(statistiques.tauxEtapesValidees()).isEqualByComparingTo("33.3");
        assertThat(statistiques.reunionsDuMois()).isEqualTo(4);
        assertThat(statistiques.parStatut()).extracting(NombreParLibelle::nombre).containsExactly(0L, 3L, 1L, 0L);
    }

    @Test
    void tauxAbsentSansEtape() {
        assertThat(consulter(0, 0).tauxEtapesValidees()).isNull();
    }
}
