package tn.iit.stages.dto.form;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Création ou modification d'un enseignant. Le mot de passe est obligatoire à la création seulement. */
public record EnseignantForm(
    @NotBlank @Size(max = 254) String nom,
    @NotBlank @Size(max = 254) String prenom,
    @NotBlank @Email @Size(max = 254) String email,
    @Size(max = 254) String telephone,
    @Size(max = 254) String grade,
    @Size(max = 254) String specialite,
    @Size(max = 254) String departement,
    @Size(max = 100) String motDePasse
) {

    /** Évite d'écrire le mot de passe dans les journaux. */
    @Override
    public String toString() {
        return "EnseignantForm[email=" + email + "]";
    }
}
