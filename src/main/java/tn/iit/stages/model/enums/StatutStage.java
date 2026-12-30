package tn.iit.stages.model.enums;

import java.util.Set;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Cycle de vie d'un stage, avec le texte affiché à l'utilisateur. */
@Getter
@RequiredArgsConstructor
public enum StatutStage {
    EN_ATTENTE_AFFECTATION("En attente d'affectation"),
    EN_COURS("En cours"),
    TERMINE("Terminé"),
    ANNULE("Annulé");

    /** Statuts pendant lesquels le stage occupe l'étudiant et l'encadrant. */
    public static final Set<StatutStage> ACTIFS = Set.of(EN_ATTENTE_AFFECTATION, EN_COURS);

    private final String libelle;
}
