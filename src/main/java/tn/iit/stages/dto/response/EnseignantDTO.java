package tn.iit.stages.dto.response;

/** Données d'un enseignant envoyées aux pages et à l'API, sans le mot de passe. */
public record EnseignantDTO(
    Long id,
    String nom,
    String prenom,
    String email,
    String telephone,
    String grade,
    String specialite,
    String departement
) {
}
