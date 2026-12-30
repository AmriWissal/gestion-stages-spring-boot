package tn.iit.stages.dto.response;

/** Données d'une entreprise envoyées aux pages et à l'API. */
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
