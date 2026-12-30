package tn.iit.stages.controller.web.adapter;

import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tn.iit.stages.controller.web.enseignant.EncadrementVue;
import tn.iit.stages.dto.response.EtapeDTO;
import tn.iit.stages.dto.response.LivrableDTO;
import tn.iit.stages.dto.response.ObservationDTO;
import tn.iit.stages.dto.response.ReunionDTO;
import tn.iit.stages.dto.response.StageDTO;
import tn.iit.stages.dto.response.StageDetailDTO;
import tn.iit.stages.exception.AccesRefuseException;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.model.entity.Avancement;
import tn.iit.stages.model.entity.Livrable;
import tn.iit.stages.model.enums.TypeObservation;
import tn.iit.stages.service.StageService;

/** Relie la liste et la fiche des stages de l'enseignant à {@link StageService}. */
@Component
@RequiredArgsConstructor
public class EncadrementAdapter implements EncadrementVue {

    private final StageService service;

    @Override
    public List<Resume> lister(String identifiant) {
        return service.listerPourEncadrant(identifiant).stream().map(EncadrementAdapter::versResume).toList();
    }

    /** Le stage d'un autre encadrant est présenté comme absent, sans révéler qu'il existe. */
    @Override
    public Optional<Fiche> consulter(String identifiant, long stageId) {
        try {
            return Optional.of(versFiche(service.consulterPourEncadrant(stageId, identifiant)));
        } catch (RessourceIntrouvableException | AccesRefuseException ex) {
            return Optional.empty();
        }
    }

    /** La page compare « encadrant » au compte connecté : il s'agit donc de l'e-mail, pas du nom. */
    private static Resume versResume(StageDTO dto) {
        return new Resume(dto.id(), dto.emailEncadrant(), dto.etudiant(), dto.matricule(), dto.entreprise(),
            dto.sujet(), dto.tauxAvancement());
    }

    private static Fiche versFiche(StageDetailDTO detail) {
        StageDTO stage = detail.stage();
        return new Fiche(
            versResume(stage), stage.emailEtudiant(),
            stage.tuteur() == null ? "non renseigné" : stage.tuteur(),
            stage.statut().getLibelle(), stage.dateDebut(), stage.dateFin(), stage.description(),
            detail.etapes().stream().map(EncadrementAdapter::versEvenement).toList(),
            // Les demandes sans date ont leur propre bloc dans la page
            detail.reunions().stream().filter(reunion -> reunion.dateHeure() != null)
                .map(EncadrementAdapter::versEvenement).toList(),
            detail.observations().stream().map(EncadrementAdapter::versEvenement).toList(),
            detail.livrables().stream().map(EncadrementAdapter::versLivrable).toList());
    }

    private static Evenement versEvenement(EtapeDTO etape) {
        return new Evenement(etape.dateEcheance(), etape.libelle(), etape.description());
    }

    private static Evenement versEvenement(ReunionDTO reunion) {
        String description = reunion.compteRendu() != null ? reunion.compteRendu() : reunion.ordreDuJour();
        return new Evenement(reunion.dateHeure().toLocalDate(), reunion.objet(), description);
    }

    private static Evenement versEvenement(ObservationDTO observation) {
        String titre = observation.type() == TypeObservation.RECOMMANDATION ? "Recommandation" : "Observation";
        return new Evenement(observation.dateCreation().toLocalDate(), titre, observation.contenu());
    }

    private static Livrable versLivrable(LivrableDTO livrable) {
        List<Avancement> historique = livrable.avancements().stream()
            .map(avancement -> new Avancement(avancement.dateDeclaration().toLocalDate(),
                avancement.pourcentage(), avancement.commentaire(), avancement.difficultes()))
            .toList();
        return new Livrable(livrable.titre(), livrable.url(), livrable.dateDepot().toLocalDate(), historique);
    }
}
