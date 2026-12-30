package tn.iit.stages.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import tn.iit.stages.model.enums.OrigineReunion;
import tn.iit.stages.model.enums.StatutReunion;

/** Réunion ou demande de réunion. La date est nulle tant que la demande n'est pas acceptée. */
@Schema(description = "Réunion de suivi ou demande de réunion")
public record ReunionDTO(
    @Schema(description = "Identifiant technique de la réunion", example = "5")
    Long id,
    @Schema(description = "Identifiant du stage concerné", example = "1")
    Long stageId,
    @Schema(description = "Nom complet de l'étudiant", example = "Yessine Ben Ameur")
    String etudiant,
    @Schema(description = "Objet de la réunion", example = "Point d'avancement sprint 2")
    String objet,
    @Schema(description = "Ordre du jour", nullable = true)
    String ordreDuJour,
    @Schema(description = "Origine de la réunion (ENSEIGNANT ou ETUDIANT)", example = "ENSEIGNANT")
    OrigineReunion origine,
    @Schema(description = "Statut de la réunion (inclut DEMANDEE et REFUSEE)", example = "PLANIFIEE")
    StatutReunion statut,
    @Schema(description = "Date de création de la demande (si origine ETUDIANT)", nullable = true)
    LocalDateTime dateDemande,
    @Schema(description = "Créneau souhaité par l'étudiant (si origine ETUDIANT)", nullable = true)
    LocalDateTime creneauSouhaite,
    @Schema(description = "Date et heure planifiées", example = "2027-03-15T10:30:00", nullable = true)
    LocalDateTime dateHeure,
    @Schema(description = "Durée prévue en minutes", example = "30")
    int dureeMinutes,
    @Schema(description = "Lieu physique", example = "Salle B12", nullable = true)
    String lieu,
    @Schema(description = "Lien de visioconférence", nullable = true)
    String lienVisio,
    @Schema(description = "Motif du refus si la demande a été refusée", nullable = true)
    String motifRefus,
    @Schema(description = "Compte rendu rédigé après la réunion", nullable = true)
    String compteRendu) {
}
