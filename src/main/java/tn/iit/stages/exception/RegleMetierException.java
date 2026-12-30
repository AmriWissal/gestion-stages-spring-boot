package tn.iit.stages.exception;

import lombok.Getter;

/** L'opération est refusée par une règle de gestion. */
@Getter
public class RegleMetierException extends RuntimeException {

    /** Règle violée, pour réagir sans analyser le texte du message. */
    private final Regle regle;

    public RegleMetierException(String message) {
        this(Regle.AUTRE, message);
    }

    public RegleMetierException(Regle regle, String message) {
        super(message);
        this.regle = regle;
    }
}
