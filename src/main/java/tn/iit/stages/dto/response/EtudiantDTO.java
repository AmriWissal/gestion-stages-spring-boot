package tn.iit.stages.dto.response;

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
