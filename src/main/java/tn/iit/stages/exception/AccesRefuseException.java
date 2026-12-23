package tn.iit.stages.exception;

import org.springframework.security.access.AccessDeniedException;

/**
 * L'utilisateur connecté agit sur le stage d'une autre personne.
 * Hérite de l'exception de Spring Security : les gestionnaires d'erreurs répondent déjà 403.
 */
public class AccesRefuseException extends AccessDeniedException {

    public AccesRefuseException(String message) {
        super(message);
    }
}
