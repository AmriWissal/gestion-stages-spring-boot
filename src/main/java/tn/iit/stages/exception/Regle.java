package tn.iit.stages.exception;

/** Règles de gestion que les pages ou l'API doivent pouvoir distinguer. */
public enum Regle {
    ETUDIANT_DEJA_EN_STAGE,
    ENCADRANT_COMPLET,
    ETAPE_DEJA_VALIDEE,
    ETAPE_PRECEDENTE_NON_VALIDEE,
    ETAPE_NON_DECLAREE,
    CRENEAU_OCCUPE,
    DEMANDE_DEJA_EN_ATTENTE,
    DEMANDE_DEJA_TRAITEE,
    STATUT_INCOMPATIBLE,
    DATE_INVALIDE,
    DONNEE_INVALIDE,
    AUTRE
}
