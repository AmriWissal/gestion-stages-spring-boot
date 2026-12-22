package tn.iit.stages.controller.web.admin;

import java.time.LocalDate;
import java.util.List;

/** Port de présentation à adapter au service #21. Les écritures doivent
 * recontrôler les disponibilités en transaction, même après affichage. */
public interface StagesVue {
    record Choix(long id, String libelle) {}
    record Ligne(long id, String sujet, String etudiant, String entreprise,
                 LocalDate debut, LocalDate fin, String encadrant) {}
    record Creation(long etudiantId, long entrepriseId, String sujet,
                    String description, LocalDate debut, LocalDate fin) {}
    enum Resultat { OK, DEJA_INSCRIT, COMPLET, INTROUVABLE }

    List<Ligne> stages();
    List<Choix> etudiantsSansStage();
    List<Choix> entreprises();
    List<Choix> enseignants();
    Resultat creer(Creation demande);
    Resultat affecter(long stageId, long enseignantId);
}
