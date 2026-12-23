package tn.iit.stages.exception;

import lombok.Getter;

/** Une valeur qui doit être unique est déjà utilisée. */
@Getter
public class DoublonException extends RuntimeException {

    /** Nom du champ concerné, pour afficher l'erreur au bon endroit. */
    private final String champ;

    public DoublonException(String champ, String message) {
        super(message);
        this.champ = champ;
    }
}
