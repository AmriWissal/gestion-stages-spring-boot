package tn.iit.stages.controller.web.admin;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.validation.constraints.*;

// Contrat de présentation à adapter aux DTO et exceptions du ticket 14.
public interface EntreprisesVue {
    record Fiche(long id, String raisonSociale, String secteur, String adresse, String ville, String emailContact, String telephone, String tuteurNom, String tuteurEmail, boolean lieAuStage) {}
    record Saisie(
        @NotBlank(message="Champ obligatoire") @Size(max=254) String raisonSociale,
        @Size(max=254) String secteur,
        @Size(max=254) String adresse,
        @NotBlank(message="Champ obligatoire") @Size(max=254) String ville,
        @NotBlank(message="Champ obligatoire") @Email(message="Adresse invalide") @Size(max=254) String emailContact,
        @Size(max=254) String telephone,
        @Size(max=254) String tuteurNom,
        @Email(message="Adresse invalide") @Size(max=254) String tuteurEmail
    ) {
        @Override public String toString() { return "Saisie confidentielle"; }
    }

    enum Resultat { OK, EMAIL_PRIS, ABSENT, REFUS, LIE_AU_STAGE }
    Page<Fiche> rechercher(String terme, Pageable pagination);
    Optional<Fiche> lire(long id);
    Resultat creer(Saisie saisie);
    Resultat modifier(long id, Saisie saisie);
    // Vérifier les liens aux stages dans la transaction de suppression (#14).
    Resultat supprimer(long id);
}
