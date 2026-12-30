package tn.iit.stages.controller.web.admin;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.validation.constraints.*;

// Contrat de présentation à adapter aux DTO et exceptions du ticket 14.
public interface EnseignantsVue {
    record Fiche(long id, String nom, String prenom, String email, String telephone, String grade, String specialite, String departement, boolean lieAuStage) {}
    record Saisie(
        @NotBlank(message="Champ obligatoire") @Size(max=254) String nom,
        @NotBlank(message="Champ obligatoire") @Size(max=254) String prenom,
        @NotBlank(message="Champ obligatoire") @Email(message="Adresse invalide") @Size(max=254) String email,
        @Size(max=254) String telephone,
        @Size(max=254) String grade,
        @Size(max=254) String specialite,
        @Size(max=254) String departement,
        @Size(max=100) String motDePasse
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
