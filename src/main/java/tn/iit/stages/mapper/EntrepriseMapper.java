package tn.iit.stages.mapper;

import org.springframework.stereotype.Component;
import tn.iit.stages.dto.form.EntrepriseForm;
import tn.iit.stages.dto.response.EntrepriseDTO;
import tn.iit.stages.model.entity.Entreprise;

/** Conversions entre l'entité Entreprise, son formulaire et son DTO. */
@Component
public class EntrepriseMapper {

    public EntrepriseDTO versDTO(Entreprise entreprise) {
        return new EntrepriseDTO(
            entreprise.getId(),
            entreprise.getRaisonSociale(),
            entreprise.getSecteur(),
            entreprise.getAdresse(),
            entreprise.getVille(),
            entreprise.getEmailContact(),
            entreprise.getTelephone(),
            entreprise.getTuteurNom(),
            entreprise.getTuteurEmail());
    }

    /** Recopie le formulaire dans l'entité. */
    public void appliquer(EntrepriseForm form, Entreprise entreprise) {
        entreprise.setRaisonSociale(form.raisonSociale().strip());
        entreprise.setSecteur(Textes.videEnNull(form.secteur()));
        entreprise.setAdresse(Textes.videEnNull(form.adresse()));
        entreprise.setVille(form.ville().strip());
        entreprise.setEmailContact(form.emailContact());
        entreprise.setTelephone(Textes.videEnNull(form.telephone()));
        entreprise.setTuteurNom(Textes.videEnNull(form.tuteurNom()));
        entreprise.setTuteurEmail(Textes.videEnNull(form.tuteurEmail()));
    }
}
