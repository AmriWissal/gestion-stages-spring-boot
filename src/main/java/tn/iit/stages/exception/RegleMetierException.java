package tn.iit.stages.exception;

/** L'opération est refusée par une règle de gestion. */
public class RegleMetierException extends RuntimeException {

    public RegleMetierException(String message) {
        super(message);
    }
}
