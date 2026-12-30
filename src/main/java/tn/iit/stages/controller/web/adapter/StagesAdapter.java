package tn.iit.stages.controller.web.adapter;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tn.iit.stages.controller.web.admin.StagesVue;
import tn.iit.stages.dto.form.StageForm;
import tn.iit.stages.dto.response.StageDTO;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.service.EnseignantService;
import tn.iit.stages.service.EntrepriseService;
import tn.iit.stages.service.StageService;

/** Relie les pages de gestion des stages à {@link StageService}. */
@Component
@RequiredArgsConstructor
public class StagesAdapter implements StagesVue {

    private final StageService stages;
    private final EnseignantService enseignants;
    private final EntrepriseService entreprises;

    @Override
    public List<Ligne> stages() {
        return stages.lister(null, null, null).stream().map(StagesAdapter::versLigne).toList();
    }

    @Override
    public List<Choix> etudiantsSansStage() {
        return stages.etudiantsDisponibles().stream()
            .map(dto -> new Choix(dto.id(), dto.prenom() + " " + dto.nom() + " · " + dto.matricule()))
            .toList();
    }

    @Override
    public List<Choix> entreprises() {
        return entreprises.lister().stream().map(dto -> new Choix(dto.id(), dto.raisonSociale())).toList();
    }

    @Override
    public List<Choix> enseignants() {
        return enseignants.lister().stream()
            .map(dto -> new Choix(dto.id(), dto.prenom() + " " + dto.nom())).toList();
    }

    @Override
    public Resultat creer(Creation demande) {
        return executer(() -> stages.creer(new StageForm(demande.etudiantId(), demande.entrepriseId(),
            demande.sujet(), demande.description(), demande.debut(), demande.fin())));
    }

    @Override
    public Resultat affecter(long stageId, long enseignantId) {
        return executer(() -> stages.affecterEncadrant(stageId, enseignantId));
    }

    /** Exécute l'opération et traduit les exceptions métier en résultat pour la page. */
    private static Resultat executer(Runnable operation) {
        try {
            operation.run();
            return Resultat.OK;
        } catch (RessourceIntrouvableException ex) {
            return Resultat.INTROUVABLE;
        } catch (RegleMetierException ex) {
            return switch (ex.getRegle()) {
                case ETUDIANT_DEJA_EN_STAGE -> Resultat.DEJA_INSCRIT;
                case ENCADRANT_COMPLET -> Resultat.COMPLET;
                default -> Resultat.INTROUVABLE;
            };
        }
    }

    private static Ligne versLigne(StageDTO dto) {
        return new Ligne(dto.id(), dto.sujet(), dto.etudiant(), dto.entreprise(), dto.dateDebut(),
            dto.dateFin(), dto.encadrant(), dto.statut().name(), dto.description());
    }
}
