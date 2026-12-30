package tn.iit.stages.mapper;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tn.iit.stages.dto.form.StageForm;
import tn.iit.stages.dto.response.StageDTO;
import tn.iit.stages.dto.response.StageDetailDTO;
import tn.iit.stages.dto.response.StageEtudiantResponse;
import tn.iit.stages.dto.response.StageEtudiantResponse.EncadrantResume;
import tn.iit.stages.dto.response.StageEtudiantResponse.EntrepriseResume;
import tn.iit.stages.model.entity.Enseignant;
import tn.iit.stages.model.entity.Entreprise;
import tn.iit.stages.model.entity.Etudiant;
import tn.iit.stages.model.entity.Stage;

/** Conversions entre l'entité Stage, son formulaire et ses DTO. */
@Component
@RequiredArgsConstructor
public class StageMapper {

    private final SuiviMapper suivi;

    public StageDTO versDTO(Stage stage) {
        Etudiant etudiant = stage.getEtudiant();
        Entreprise entreprise = stage.getEntreprise();
        Enseignant encadrant = stage.getEncadrant();
        return new StageDTO(
            stage.getId(), stage.getSujet(), stage.getDescription(), stage.getDateDebut(), stage.getDateFin(),
            stage.getStatut(), stage.getTauxAvancement(),
            etudiant.getNomComplet(), etudiant.getMatricule(), etudiant.getEmail(),
            entreprise.getRaisonSociale(), entreprise.getTuteurNom(),
            encadrant == null ? null : encadrant.getNomComplet(),
            encadrant == null ? null : encadrant.getEmail());
    }

    public StageDetailDTO versDetail(Stage stage) {
        return new StageDetailDTO(
            versDTO(stage),
            stage.getEtapes().stream().map(suivi::versDTO).toList(),
            stage.getReunions().stream().map(suivi::versDTO).toList(),
            stage.getObservations().stream().map(suivi::versDTO).toList(),
            stage.getLivrables().stream().map(suivi::versDTO).toList());
    }

    public StageEtudiantResponse versStageEtudiantResponse(Stage stage) {
        Entreprise entreprise = stage.getEntreprise();
        Enseignant encadrant = stage.getEncadrant();
        EntrepriseResume entrepriseResume = new EntrepriseResume(
            entreprise.getId(),
            entreprise.getRaisonSociale(),
            entreprise.getSecteur(),
            entreprise.getAdresse(),
            entreprise.getVille(),
            entreprise.getEmailContact(),
            entreprise.getTuteurNom());
        EncadrantResume encadrantResume = encadrant == null ? null : new EncadrantResume(
            encadrant.getId(),
            encadrant.getNom(),
            encadrant.getPrenom(),
            encadrant.getEmail(),
            encadrant.getDepartement(),
            encadrant.getGrade());
        return new StageEtudiantResponse(
            stage.getId(),
            stage.getSujet(),
            stage.getDescription(),
            stage.getDateDebut(),
            stage.getDateFin(),
            stage.getStatut(),
            stage.getTauxAvancement(),
            entrepriseResume,
            encadrantResume);
    }

    /** Recopie les champs simples. L'étudiant et l'entreprise sont chargés par le service. */
    public void appliquer(StageForm form, Stage stage) {
        stage.setSujet(form.sujet().strip());
        stage.setDescription(Textes.videEnNull(form.description()));
        stage.setDateDebut(form.dateDebut());
        stage.setDateFin(form.dateFin());
    }
}
