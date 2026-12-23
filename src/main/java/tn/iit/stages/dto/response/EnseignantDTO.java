package tn.iit.stages.dto.response;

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
