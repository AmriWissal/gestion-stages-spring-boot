package tn.iit.stages.exception;

/** Le dossier demandé n'existe pas ou n'existe plus. */
public class RessourceIntrouvableException extends RuntimeException {

    public RessourceIntrouvableException(String message) {
        super(message);
    }
}
