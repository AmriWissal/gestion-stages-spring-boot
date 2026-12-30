package tn.iit.stages.controller.web.enseignant;

import java.time.LocalDate;
import java.util.List;

/** Contrat SSR pour le service #22. Les écritures doivent recontrôler en
 * transaction le propriétaire, les droits et l'ordre des étapes. Le stage
 * de retour doit être déterminé par le service à partir de l'étape. */
public interface SuiviPedagogiqueVue {
    enum Type { OBSERVATION, RECOMMANDATION }
    enum Statut { A_FAIRE, DECLAREE, VALIDEE, REJETEE }
    enum Code { OK, INTERDIT, ABSENT, DEJA_VALIDEE, PRECEDENTE, NON_DECLAREE, INVALIDE }
    record Etape(long id, String libelle, LocalDate echeance, Statut statut) {}
    record Resultat(Code code, long stageId) {}

    List<Etape> etapes(long stageId, String enseignantConnecte);
    Resultat validerEtape(long id, String enseignantConnecte);
    // Les deux espaces doivent relire ces observations depuis la même source.
    Resultat ajouter(long stageId, String enseignantConnecte, Type type, String contenu);
}
