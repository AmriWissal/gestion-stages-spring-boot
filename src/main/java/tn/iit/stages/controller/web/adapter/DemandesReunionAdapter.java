package tn.iit.stages.controller.web.adapter;

import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tn.iit.stages.controller.web.enseignant.DemandesReunionVue;
import tn.iit.stages.exception.AccesRefuseException;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.service.SuiviService;

/** Relie les demandes de réunion des étudiants à {@link SuiviService}. */
@Component
@RequiredArgsConstructor
public class DemandesReunionAdapter implements DemandesReunionVue {

    private final SuiviService service;

    @Override
    public List<Demande> enAttente(String login) {
        return service.listerDemandesEnAttente(login).stream()
            .map(dto -> new Demande(dto.id(), dto.stageId(), login, dto.etudiant(), dto.objet(),
                dto.ordreDuJour(), dto.creneauSouhaite()))
            .toList();
    }

    @Override
    public Decision accepter(String login, long stageId, long id, LocalDateTime dateHeure,
            String lieu, String lienVisio) {
        return executer(() -> service.accepterDemande(id, dateHeure, lieu, lienVisio, login));
    }

    @Override
    public Decision refuser(String login, long stageId, long id, String motif) {
        return executer(() -> service.refuserDemande(id, motif, login));
    }

    /** Exécute l'opération et traduit les exceptions métier en décision pour la page. */
    private static Decision executer(Runnable operation) {
        try {
            operation.run();
            return Decision.OK;
        } catch (RessourceIntrouvableException | AccesRefuseException ex) {
            return Decision.ABSENTE;
        } catch (RegleMetierException ex) {
            return switch (ex.getRegle()) {
                case DEMANDE_DEJA_TRAITEE -> Decision.DEJA_TRAITEE;
                case CRENEAU_OCCUPE -> Decision.CONFLIT;
                default -> Decision.INVALIDE;
            };
        }
    }
}
