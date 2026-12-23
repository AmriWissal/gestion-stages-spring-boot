package tn.iit.stages.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import tn.iit.stages.model.enums.Role;

/**
 * Profil public de l'étudiant connecté exposé par l'API REST ({@code GET /api/etudiant/profil}).
 * Ne contient aucune donnée sensible (jamais de mot de passe ni d'entité JPA).
 */
@Schema(description = "Profil de l'étudiant authentifié")
public record EtudiantProfilResponse(
        @Schema(description = "Identifiant technique de l'étudiant", example = "12")
        Long id,
        @Schema(description = "Matricule unique de l'étudiant", example = "IIT-2026-042")
        String matricule,
        @Schema(description = "Nom de famille", example = "Ben Ameur")
        String nom,
        @Schema(description = "Prénom", example = "Yessine")
        String prenom,
        @Schema(description = "Adresse e-mail universitaire (identifiant de connexion)",
                example = "yessine.benameur@iit.tn")
        String email,
        @Schema(description = "Filière académique", example = "Génie Logiciel", nullable = true)
        String filiere,
        @Schema(description = "Niveau d'études", example = "3GL", nullable = true)
        String niveau,
        @Schema(description = "Numéro de téléphone", example = "+216 20 000 000", nullable = true)
        String telephone,
        @Schema(description = "Rôle applicatif de l'utilisateur", example = "ETUDIANT")
        Role role
) {
}
