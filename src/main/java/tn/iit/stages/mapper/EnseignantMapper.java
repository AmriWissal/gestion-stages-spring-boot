package tn.iit.stages.mapper;

import org.springframework.stereotype.Component;
import tn.iit.stages.dto.form.EnseignantForm;
import tn.iit.stages.dto.response.EnseignantDTO;
import tn.iit.stages.model.entity.Enseignant;

/** Conversions entre l'entité Enseignant, son formulaire et son DTO. */
@Component
public class EnseignantMapper {

    public EnseignantDTO versDTO(Enseignant enseignant) {
        return new EnseignantDTO(
            enseignant.getId(),
            enseignant.getNom(),
            enseignant.getPrenom(),
            enseignant.getEmail(),
            enseignant.getTelephone(),
            enseignant.getGrade(),
            enseignant.getSpecialite(),
            enseignant.getDepartement());
    }

    /** Recopie le formulaire, sauf le mot de passe, géré par le service. */
    public void appliquer(EnseignantForm form, Enseignant enseignant) {
        enseignant.setNom(form.nom().strip());
        enseignant.setPrenom(form.prenom().strip());
        enseignant.setEmail(form.email());
        enseignant.setTelephone(Textes.videEnNull(form.telephone()));
        enseignant.setGrade(Textes.videEnNull(form.grade()));
        enseignant.setSpecialite(Textes.videEnNull(form.specialite()));
        enseignant.setDepartement(Textes.videEnNull(form.departement()));
    }
}
