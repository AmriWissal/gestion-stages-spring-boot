package tn.iit.stages.dto.form;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Création ou modification d'un étudiant. Le mot de passe est obligatoire à la création seulement. */
public record EtudiantForm(
    @NotBlank @Size(max = 40) String matricule,
    @NotBlank @Size(max = 254) String nom,
    @NotBlank @Size(max = 254) String prenom,
    @NotBlank @Email @Size(max = 254) String email,
    @Size(max = 254) String telephone,
    @Size(max = 50) String niveau,
    @Size(max = 100) String filiere,
    @Size(max = 100) String motDePasse
) {

    /** Évite d'écrire le mot de passe dans les journaux. */
    @Override
    public String toString() {
        return "EtudiantForm[email=" + email + "]";
    }
}
