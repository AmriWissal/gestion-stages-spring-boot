package tn.iit.stages.dto.response;

public record EntrepriseDTO(
    Long id,
    String raisonSociale,
    String secteur,
    String adresse,
    String ville,
    String emailContact,
    String telephone,
    String tuteurNom,
    String tuteurEmail
) {
}
