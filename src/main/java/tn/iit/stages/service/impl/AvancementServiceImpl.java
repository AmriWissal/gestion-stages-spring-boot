package tn.iit.stages.service.impl;

import java.time.Clock;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.dto.request.AvancementRequest;
import tn.iit.stages.dto.response.AvancementDTO;
import tn.iit.stages.dto.response.EtapeDTO;
import tn.iit.stages.exception.Regle;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.mapper.SuiviMapper;
import tn.iit.stages.mapper.Textes;
import tn.iit.stages.model.entity.Avancement;
import tn.iit.stages.model.entity.EtapeStage;
import tn.iit.stages.model.entity.Livrable;
import tn.iit.stages.repository.EtapeStageRepository;
import tn.iit.stages.repository.LivrableRepository;
import tn.iit.stages.service.AccesStage;
import tn.iit.stages.service.AvancementService;

/** Règles des déclarations : l'étudiant agit seulement sur son stage en cours. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AvancementServiceImpl implements AvancementService {

    private final AccesStage acces;
    private final LivrableRepository livrables;
    private final EtapeStageRepository etapes;
    private final SuiviMapper mapper;
    private final Clock horloge;

    @Override
    @Transactional
    public AvancementDTO declarer(Long livrableId, AvancementRequest demande, String emailEtudiant) {
        Long stageId = livrables.trouverStageId(livrableId).orElseThrow(AvancementServiceImpl::livrableAbsent);
        acces.verrouillerPourEtudiant(stageId, emailEtudiant);
        Livrable livrable = livrables.findById(livrableId).orElseThrow(AvancementServiceImpl::livrableAbsent);
        if (demande.pourcentage() == null || Textes.videEnNull(demande.commentaire()) == null) {
            throw new RegleMetierException(Regle.DONNEE_INVALIDE,
                "Le pourcentage et le commentaire sont obligatoires.");
        }

        Avancement avancement = livrable.declarerAvancement(demande.pourcentage(),
            demande.commentaire().strip(), Textes.videEnNull(demande.difficultes()), LocalDateTime.now(horloge));
        // Enregistre maintenant, pour renvoyer l'identifiant créé par la base
        livrables.flush();
        return mapper.versDTO(avancement);
    }

    @Override
    @Transactional
    public EtapeDTO declarerEtape(Long etapeId, String emailEtudiant) {
        Long stageId = etapes.trouverStageId(etapeId).orElseThrow(AvancementServiceImpl::etapeAbsente);
        acces.verrouillerPourEtudiant(stageId, emailEtudiant);
        EtapeStage etape = etapes.findById(etapeId).orElseThrow(AvancementServiceImpl::etapeAbsente);
        etape.declarer();
        return mapper.versDTO(etape);
    }

    private static RessourceIntrouvableException livrableAbsent() {
        return new RessourceIntrouvableException("Livrable introuvable.");
    }

    private static RessourceIntrouvableException etapeAbsente() {
        return new RessourceIntrouvableException("Étape introuvable.");
    }
}
