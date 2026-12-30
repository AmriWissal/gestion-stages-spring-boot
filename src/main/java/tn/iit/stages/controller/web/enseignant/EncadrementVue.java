package tn.iit.stages.controller.web.enseignant;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** À adapter au service #21. Filtrer les deux lectures par encadrant
 * authentifié, y compris la recherche par identifiant de stage. */
public interface EncadrementVue {
    record Resume(long id, String encadrant, String etudiant, String matricule,
                  String entreprise, String sujet, int progression) {}
    record Evenement(LocalDate date, String titre, String description) {}
    record Avancement(LocalDate date, int pourcentage, String commentaire, String difficultes) {}
    record Livrable(String titre, String url, LocalDate depot, List<Avancement> historique) {
        public boolean lienValide() {
            if (url == null) return false;
            try {
                var uri = java.net.URI.create(url);
                return uri.getHost() != null && uri.getUserInfo() == null
                        && ("https".equalsIgnoreCase(uri.getScheme())
                        || "http".equalsIgnoreCase(uri.getScheme()));
            } catch (IllegalArgumentException ex) {
                return false;
            }
        }
    }
    record Fiche(Resume stage, String email, String tuteur, String statut,
                 LocalDate debut, LocalDate fin, String description,
                 List<Evenement> etapes, List<Evenement> reunions,
                 List<Evenement> observations, List<Livrable> livrables) {}

    List<Resume> lister(String identifiant);
    Optional<Fiche> consulter(String identifiant, long stageId);
}
