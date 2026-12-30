package tn.iit.stages.controller.web.enseignant;

import java.time.LocalDateTime;
import java.util.List;

/** Adaptateur SSR du service #47. Les décisions doivent vérifier en transaction
 * le rattachement enseignant/stage/demande et le statut DEMANDEE.
 * Une acceptation rend la réunion visible dans l'agenda #25. */
public interface DemandesReunionVue {
    record Demande(long id, long stageId, String encadrant, String etudiant,
                   String objet, String ordreDuJour, LocalDateTime souhaite) {
        public String creneau() {
            return souhaite == null ? "" : souhaite.format(
                    java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"));
        }
    }
    enum Decision { OK, ABSENTE, DEJA_TRAITEE, CONFLIT, INVALIDE }

    List<Demande> enAttente(String login);
    Decision accepter(String login, long stageId, long id, LocalDateTime dateHeure,
                      String lieu, String lienVisio);
    Decision refuser(String login, long stageId, long id, String motif);
}
