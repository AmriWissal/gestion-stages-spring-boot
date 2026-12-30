package tn.iit.stages.service.impl;

import java.time.Clock;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.dto.request.LivrableRequest;
import tn.iit.stages.dto.response.LivrableDTO;
import tn.iit.stages.exception.Regle;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.mapper.SuiviMapper;
import tn.iit.stages.mapper.Textes;
import tn.iit.stages.model.entity.EtapeStage;
import tn.iit.stages.model.entity.Livrable;
import tn.iit.stages.model.entity.Stage;
import tn.iit.stages.repository.LivrableRepository;
import tn.iit.stages.service.AccesStage;
import tn.iit.stages.service.LienWeb;
import tn.iit.stages.service.LivrableService;

/** Règles des livrables : lien valide, et étape appartenant au même stage. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LivrableServiceImpl implements LivrableService {

    private final AccesStage acces;
    private final LivrableRepository livrables;
    private final SuiviMapper mapper;
    private final Clock horloge;

    @Override
    @Transactional
    public LivrableDTO ajouter(LivrableRequest demande, String emailEtudiant) {
        Stage stage = acces.verrouillerStageEnCours(emailEtudiant);
        verifier(demande);
        Livrable livrable = new Livrable(stage, LocalDateTime.now(horloge));
        appliquer(demande, livrable);
        return mapper.versDTO(livrables.save(livrable));
    }

    @Override
    @Transactional
    public LivrableDTO modifier(Long livrableId, LivrableRequest demande, String emailEtudiant) {
        Livrable livrable = verrouiller(livrableId, emailEtudiant);
        verifier(demande);
        appliquer(demande, livrable);
        return mapper.versDTO(livrable);
    }

    @Override
    @Transactional
    public void supprimer(Long livrableId, String emailEtudiant) {
        Livrable livrable = verrouiller(livrableId, emailEtudiant);
        // Retiré du stage, le livrable est supprimé de la base (orphanRemoval)
        livrable.getStage().getLivrables().remove(livrable);
    }

    private Livrable verrouiller(Long livrableId, String emailEtudiant) {
        Long stageId = livrables.trouverStageId(livrableId).orElseThrow(LivrableServiceImpl::introuvable);
        acces.verrouillerPourEtudiant(stageId, emailEtudiant);
        return livrables.findById(livrableId).orElseThrow(LivrableServiceImpl::introuvable);
    }

    private static void verifier(LivrableRequest demande) {
        if (Textes.videEnNull(demande.titre()) == null) {
            throw new RegleMetierException(Regle.DONNEE_INVALIDE, "Le titre du livrable est obligatoire.");
        }
        LienWeb.exigerValide(demande.url());
    }

    private static void appliquer(LivrableRequest demande, Livrable livrable) {
        livrable.setTitre(demande.titre().strip());
        livrable.setUrl(demande.url().strip());
        livrable.setDescription(Textes.videEnNull(demande.description()));
        livrable.setEtape(trouverEtape(livrable.getStage(), demande.etapeId()));
    }

    /** Cherche l'étape dans le stage de l'étudiant : celle d'un autre stage est donc refusée. */
    private static EtapeStage trouverEtape(Stage stage, Long etapeId) {
        if (etapeId == null) {
            return null;
        }
        return stage.getEtapes().stream().filter(etape -> etapeId.equals(etape.getId())).findFirst()
            .orElseThrow(() -> new RessourceIntrouvableException("Cette étape n'appartient pas à votre stage."));
    }

    private static RessourceIntrouvableException introuvable() {
        return new RessourceIntrouvableException("Livrable introuvable.");
    }
}
