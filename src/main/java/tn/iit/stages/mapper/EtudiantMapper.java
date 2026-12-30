package tn.iit.stages.mapper;

import org.springframework.stereotype.Component;
import tn.iit.stages.dto.form.EtudiantForm;
import tn.iit.stages.dto.response.EtudiantDTO;
import tn.iit.stages.dto.response.EtudiantProfilResponse;
import tn.iit.stages.model.entity.Etudiant;

/** Conversions entre l'entité Etudiant, son formulaire et son DTO. */
@Component
public class EtudiantMapper {

    public EtudiantDTO versDTO(Etudiant etudiant) {
        return new EtudiantDTO(
            etudiant.getId(),
            etudiant.getMatricule(),
            etudiant.getNom(),
            etudiant.getPrenom(),
            etudiant.getEmail(),
            etudiant.getTelephone(),
            etudiant.getNiveau(),
            etudiant.getFiliere());
    }

    public EtudiantProfilResponse versProfilResponse(Etudiant etudiant) {
        return new EtudiantProfilResponse(
            etudiant.getId(),
            etudiant.getMatricule(),
            etudiant.getNom(),
            etudiant.getPrenom(),
            etudiant.getEmail(),
            etudiant.getFiliere(),
            etudiant.getNiveau(),
            etudiant.getTelephone(),
            etudiant.getRole());
    }

    /** Recopie le formulaire, sauf le mot de passe, géré par le service. */
    public void appliquer(EtudiantForm form, Etudiant etudiant) {
        etudiant.setMatricule(form.matricule().strip());
        etudiant.setNom(form.nom().strip());
        etudiant.setPrenom(form.prenom().strip());
        etudiant.setEmail(form.email());
        etudiant.setTelephone(Textes.videEnNull(form.telephone()));
        etudiant.setNiveau(Textes.videEnNull(form.niveau()));
        etudiant.setFiliere(Textes.videEnNull(form.filiere()));
    }
}
