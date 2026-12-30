package tn.iit.stages.controller.web.admin;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.validation.constraints.*;

// Contrat de présentation à adapter aux DTO et exceptions du ticket 14.
public interface EtudiantsVue {
    record Fiche(long id, String matricule, String nom, String prenom, String email) {}
    record Saisie(
        @NotBlank(message="Matricule obligatoire") @Size(max=40) String matricule,
        @NotBlank(message="Nom obligatoire") @Size(max=100) String nom,
        @NotBlank(message="Prénom obligatoire") @Size(max=100) String prenom,
        @NotBlank(message="E-mail obligatoire") @Email(message="Adresse invalide") @Size(max=254) String email,
        @Size(max=100) String motDePasse
    ) {
        @Override public String toString() { return "Saisie confidentielle"; }
    }

    enum Resultat { OK, EMAIL_PRIS, MATRICULE_PRIS, ABSENT, REFUS }
    Page<Fiche> rechercher(String terme, Pageable pagination);
    Optional<Fiche> lire(long id);
    Resultat creer(Saisie saisie);
    Resultat modifier(long id, Saisie saisie);
    Resultat supprimer(long id);
}
