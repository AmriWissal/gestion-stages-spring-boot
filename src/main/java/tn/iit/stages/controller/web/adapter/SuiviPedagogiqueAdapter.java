package tn.iit.stages.controller.web.adapter;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tn.iit.stages.controller.web.enseignant.SuiviPedagogiqueVue;
import tn.iit.stages.exception.AccesRefuseException;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.model.enums.TypeObservation;
import tn.iit.stages.service.StageService;
import tn.iit.stages.service.SuiviService;

/** Relie la validation des étapes et les observations à {@link SuiviService}. */
@Component
@RequiredArgsConstructor
public class SuiviPedagogiqueAdapter implements SuiviPedagogiqueVue {

    private final StageService stages;
    private final SuiviService suivi;

    @Override
    public List<Etape> etapes(long stageId, String enseignantConnecte) {
        return stages.consulterPourEncadrant(stageId, enseignantConnecte).etapes().stream()
            .map(dto -> new Etape(dto.id(), dto.libelle(), dto.dateEcheance(),
                Statut.valueOf(dto.statut().name())))
            .toList();
    }

    @Override
    public Resultat validerEtape(long id, String enseignantConnecte) {
        try {
            // La page de retour est celle du stage, même quand la validation est refusée
            long stageId = suivi.trouverStageDeLEtape(id, enseignantConnecte);
            return executer(stageId, () -> suivi.validerEtape(id, enseignantConnecte));
        } catch (RessourceIntrouvableException ex) {
            return new Resultat(Code.ABSENT, 0);
        } catch (AccesRefuseException ex) {
            return new Resultat(Code.INTERDIT, 0);
        }
    }

    @Override
    public Resultat ajouter(long stageId, String enseignantConnecte, Type type, String contenu) {
        return executer(stageId, () -> suivi.ajouterObservation(
            stageId, TypeObservation.valueOf(type.name()), contenu, enseignantConnecte));
    }

    /** Exécute l'opération et traduit les exceptions métier en code pour la page. */
    private static Resultat executer(long stageId, Runnable operation) {
        try {
            operation.run();
            return new Resultat(Code.OK, stageId);
        } catch (RessourceIntrouvableException ex) {
            return new Resultat(Code.ABSENT, stageId);
        } catch (AccesRefuseException ex) {
            return new Resultat(Code.INTERDIT, stageId);
        } catch (RegleMetierException ex) {
            Code code = switch (ex.getRegle()) {
                case ETAPE_DEJA_VALIDEE -> Code.DEJA_VALIDEE;
                case ETAPE_PRECEDENTE_NON_VALIDEE -> Code.PRECEDENTE;
                case ETAPE_NON_DECLAREE -> Code.NON_DECLAREE;
                default -> Code.INVALIDE;
            };
            return new Resultat(code, stageId);
        }
    }
}
