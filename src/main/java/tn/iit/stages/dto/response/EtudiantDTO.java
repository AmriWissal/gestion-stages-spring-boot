package tn.iit.stages.dto.response;

/** Données d'un étudiant envoyées aux pages et à l'API, sans le mot de passe. */
public record EtudiantDTO(
    Long id,
    String matricule,
    String nom,
    String prenom,
    String email,
    String telephone,
    String niveau,
    String filiere
) {
}
