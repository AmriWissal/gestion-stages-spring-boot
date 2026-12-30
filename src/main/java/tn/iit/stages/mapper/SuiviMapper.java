package tn.iit.stages.mapper;

import org.springframework.stereotype.Component;
import tn.iit.stages.dto.response.AvancementDTO;
import tn.iit.stages.dto.response.EtapeDTO;
import tn.iit.stages.dto.response.LivrableDTO;
import tn.iit.stages.dto.response.ObservationDTO;
import tn.iit.stages.dto.response.ReunionDTO;
import tn.iit.stages.model.entity.Avancement;
import tn.iit.stages.model.entity.EtapeStage;
import tn.iit.stages.model.entity.Livrable;
import tn.iit.stages.model.entity.Observation;
import tn.iit.stages.model.entity.Reunion;

/** Conversions des composants d'un stage vers leurs DTO. */
@Component
public class SuiviMapper {

    public EtapeDTO versDTO(EtapeStage etape) {
        return new EtapeDTO(etape.getId(), etape.getOrdre(), etape.getLibelle(), etape.getDescription(),
            etape.getDateEcheance(), etape.getStatut(), etape.getDateValidation(), etape.getMotifRejet());
    }

    public ReunionDTO versDTO(Reunion reunion) {
        return new ReunionDTO(
            reunion.getId(), reunion.getStage().getId(), reunion.getStage().getEtudiant().getNomComplet(),
            reunion.getObjet(), reunion.getOrdreDuJour(), reunion.getOrigine(), reunion.getStatut(),
            reunion.getDateDemande(), reunion.getCreneauSouhaite(), reunion.getDateHeure(),
            reunion.getDureeMinutes(), reunion.getLieu(), reunion.getLienVisio(),
            reunion.getMotifRefus(), reunion.getCompteRendu());
    }

    public ObservationDTO versDTO(Observation observation) {
        String auteur = observation.getAuteur() == null ? null : observation.getAuteur().getNomComplet();
        return new ObservationDTO(observation.getId(), observation.getType(), observation.getContenu(),
            auteur, observation.getDateCreation());
    }

    public LivrableDTO versDTO(Livrable livrable) {
        Long etapeId = livrable.getEtape() == null ? null : livrable.getEtape().getId();
        return new LivrableDTO(livrable.getId(), livrable.getTitre(), livrable.getUrl(),
            livrable.getDescription(), livrable.getDateDepot(), etapeId, livrable.getPourcentageCourant(),
            livrable.getAvancements().stream().map(this::versDTO).toList());
    }

    public AvancementDTO versDTO(Avancement avancement) {
        return new AvancementDTO(avancement.getId(), avancement.getPourcentage(), avancement.getCommentaire(),
            avancement.getDifficultes(), avancement.getDateDeclaration());
    }
}
