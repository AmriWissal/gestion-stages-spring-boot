package tn.iit.stages.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import tn.iit.stages.model.enums.StatutStage;

/**
 * Synthèse du stage de l'étudiant connecté exposée par {@code GET /api/etudiant/stage}.
 * Contient les résumés de l'entreprise et de l'encadrant (nullable), sans mot de passe,
 * proxy Hibernate ni collections imbriquées.
 */
@Schema(description = "Synthèse du stage de l'étudiant authentifié")
public record StageEtudiantResponse(
        @Schema(description = "Identifiant technique du stage", example = "1")
        Long id,
        @Schema(description = "Sujet du stage", example = "Conception d'un portail de suivi des stages")
        String sujet,
        @Schema(description = "Description détaillée du sujet", nullable = true)
        String description,
        @Schema(description = "Date de début du stage", example = "2027-02-01")
        LocalDate dateDebut,
        @Schema(description = "Date de fin prévue du stage", example = "2027-06-01")
        LocalDate dateFin,
        @Schema(description = "Statut courant du stage", example = "EN_COURS")
        StatutStage statut,
        @Schema(description = "Pourcentage d'étapes validées (0 à 100)", example = "50")
        int tauxAvancement,
        @Schema(description = "Résumé de l'entreprise d'accueil")
        EntrepriseResume entreprise,
        @Schema(description = "Résumé de l'enseignant encadrant (null tant qu'aucun encadrant n'est affecté)",
                nullable = true)
        EncadrantResume encadrant
) {

    @Schema(description = "Informations principales de l'entreprise d'accueil")
    public record EntrepriseResume(
            @Schema(description = "Identifiant de l'entreprise", example = "7")
            Long id,
            @Schema(description = "Raison sociale", example = "Alpha Technologies")
            String raisonSociale,
            @Schema(description = "Secteur d'activité", example = "Développement logiciel", nullable = true)
            String secteur,
            @Schema(description = "Adresse postale", example = "Route de Tunis km 10", nullable = true)
            String adresse,
            @Schema(description = "Ville", example = "Sfax")
            String ville,
            @Schema(description = "Adresse e-mail de contact", example = "contact@alpha.tn")
            String emailContact,
            @Schema(description = "Nom du tuteur en entreprise", example = "Karim Trabelsi", nullable = true)
            String tuteurNom
    ) {}

    @Schema(description = "Informations principales de l'enseignant encadrant")
    public record EncadrantResume(
            @Schema(description = "Identifiant de l'enseignant", example = "9")
            Long id,
            @Schema(description = "Nom de famille", example = "Ben Ali")
            String nom,
            @Schema(description = "Prénom", example = "Sami")
            String prenom,
            @Schema(description = "Adresse e-mail universitaire", example = "sami.benali@iit.tn")
            String email,
            @Schema(description = "Département", example = "Informatique", nullable = true)
            String departement,
            @Schema(description = "Grade universitaire", example = "Maître Assistant", nullable = true)
            String grade
    ) {}
}
