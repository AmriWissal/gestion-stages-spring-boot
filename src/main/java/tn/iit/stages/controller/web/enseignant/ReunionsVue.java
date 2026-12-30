package tn.iit.stages.controller.web.enseignant;

import java.time.LocalDateTime;
import java.util.List;

/** Adaptateur à fournir par intégration au service métier.
 * Pour chaque opération, vérifier côté serveur l'encadrant, le stage
 * et l'appartenance de la réunion. Revalider le statut en transaction.
 * Les demandes étudiantes sont traitées séparément (#49). */
public interface ReunionsVue {
    enum Etat { PLANIFIEE, TENUE, ANNULEE }
    enum Resultat { OK, ABSENT, CONFLIT, ETAT_INVALIDE, DATE_INVALIDE }
    record Saisie(String objet, String ordreDuJour, LocalDateTime dateHeure,
                  int dureeMinutes, String lieu, String lienVisio) {}
    record Reunion(long id, long stageId, Saisie saisie, Etat etat, String compteRendu) {}

    List<Reunion> lister(String login, long stageId);
    Resultat planifier(String login, long stageId, Saisie saisie);
    Resultat modifier(String login, long stageId, long id, Saisie saisie);
    Resultat annuler(String login, long stageId, long id);
    Resultat enregistrerCompteRendu(String login, long stageId, long id, String texte);
}
