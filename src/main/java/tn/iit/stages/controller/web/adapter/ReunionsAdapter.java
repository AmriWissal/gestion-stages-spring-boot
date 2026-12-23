package tn.iit.stages.controller.web.adapter;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tn.iit.stages.controller.web.enseignant.ReunionsVue;
import tn.iit.stages.dto.form.ReunionForm;
import tn.iit.stages.dto.response.ReunionDTO;
import tn.iit.stages.exception.AccesRefuseException;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.model.entity.Reunion;
import tn.iit.stages.service.SuiviService;

/** Relie l'agenda de l'enseignant à {@link SuiviService}. */
@Component
@RequiredArgsConstructor
public class ReunionsAdapter implements ReunionsVue {

    private final SuiviService service;

    @Override
    public List<Reunion> lister(String login, long stageId) {
        return service.listerReunions(stageId, login).stream().map(ReunionsAdapter::versReunion).toList();
    }

    @Override
    public Resultat planifier(String login, long stageId, Saisie saisie) {
        return executer(() -> service.planifierReunion(stageId, versForm(saisie), login));
    }

    @Override
    public Resultat modifier(String login, long stageId, long id, Saisie saisie) {
        return executerSurReunion(login, stageId, id, () -> service.modifierReunion(id, versForm(saisie), login));
    }

    @Override
    public Resultat annuler(String login, long stageId, long id) {
        return executerSurReunion(login, stageId, id, () -> service.annulerReunion(id, login));
    }

    @Override
    public Resultat enregistrerCompteRendu(String login, long stageId, long id, String texte) {
        return executerSurReunion(login, stageId, id, () -> service.enregistrerCompteRendu(id, texte, login));
    }

    /** Refuse une adresse qui associe la réunion à un autre stage que le sien. */
    private Resultat executerSurReunion(String login, long stageId, long id, Runnable operation) {
        return executer(() -> {
            boolean presente = service.listerReunions(stageId, login).stream().anyMatch(r -> r.id() == id);
            if (!presente) {
                throw new RessourceIntrouvableException("Réunion introuvable.");
            }
            operation.run();
        });
    }

    /** Exécute l'opération et traduit les exceptions métier en résultat pour la page. */
    private static Resultat executer(Runnable operation) {
        try {
            operation.run();
            return Resultat.OK;
        } catch (RessourceIntrouvableException | AccesRefuseException ex) {
            return Resultat.ABSENT;
        } catch (RegleMetierException ex) {
            return switch (ex.getRegle()) {
                case CRENEAU_OCCUPE -> Resultat.CONFLIT;
                case DATE_INVALIDE -> Resultat.DATE_INVALIDE;
                default -> Resultat.ETAT_INVALIDE;
            };
        }
    }

    private static ReunionForm versForm(Saisie saisie) {
        return new ReunionForm(saisie.objet(), saisie.ordreDuJour(), saisie.dateHeure(), saisie.dureeMinutes(),
            saisie.lieu(), saisie.lienVisio());
    }

    private static Reunion versReunion(ReunionDTO dto) {
        Saisie saisie = new Saisie(dto.objet(), dto.ordreDuJour(), dto.dateHeure(), dto.dureeMinutes(),
            dto.lieu(), dto.lienVisio());
        return new Reunion(dto.id(), dto.stageId(), saisie, Etat.valueOf(dto.statut().name()), dto.compteRendu());
    }
}
