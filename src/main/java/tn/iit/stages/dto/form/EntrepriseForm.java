package tn.iit.stages.dto.form;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Création ou modification d'une entreprise. */
public record EntrepriseForm(
    @NotBlank @Size(max = 254) String raisonSociale,
    @Size(max = 254) String secteur,
    @Size(max = 254) String adresse,
    @NotBlank @Size(max = 254) String ville,
    @NotBlank @Email @Size(max = 254) String emailContact,
    @Size(max = 254) String telephone,
    @Size(max = 254) String tuteurNom,
    @Email @Size(max = 254) String tuteurEmail
) {
}
