package tn.iit.stages.controller.web.admin;

import java.math.BigDecimal;
import java.util.List;

/** Port de lecture SSR à raccorder au StatistiquesDTO de #33.
 * Données déjà agrégées. Taux exprimé en pourcentage, null si sans objet. */
public interface StatistiquesVue {
    record Ligne(String libelle, long nombre) {}
    record Tableau(long totalStages, BigDecimal tauxEtapesValidees, long sansStage,
                   long reunionsDuMois, List<Ligne> statuts, List<Ligne> entreprises,
                   List<Ligne> encadrants) {
        public Tableau {
            statuts = statuts == null ? List.of() : List.copyOf(statuts);
            entreprises = entreprises == null ? List.of() : List.copyOf(entreprises);
            encadrants = encadrants == null ? List.of() : List.copyOf(encadrants);
        }
    }
    Tableau consulter();
}
