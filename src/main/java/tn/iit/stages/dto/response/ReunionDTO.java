package tn.iit.stages.dto.response;

import java.time.LocalDateTime;
import tn.iit.stages.model.enums.OrigineReunion;
import tn.iit.stages.model.enums.StatutReunion;

/** Réunion ou demande de réunion. La date est nulle tant que la demande n'est pas acceptée. */
public record ReunionDTO(
    Long id,
    Long stageId,
    String etudiant,
    String objet,
    String ordreDuJour,
    OrigineReunion origine,
    StatutReunion statut,
    LocalDateTime dateDemande,
    LocalDateTime creneauSouhaite,
    LocalDateTime dateHeure,
    int dureeMinutes,
    String lieu,
    String lienVisio,
    String motifRefus,
    String compteRendu) {
}
