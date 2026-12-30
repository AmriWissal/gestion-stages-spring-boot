package tn.iit.stages.service;

import java.net.URI;
import tn.iit.stages.exception.Regle;
import tn.iit.stages.exception.RegleMetierException;

/** Contrôle des liens saisis par les utilisateurs. */
public final class LienWeb {

    private LienWeb() {
    }

    /** N'accepte que http et https : un lien « javascript: » serait dangereux une fois affiché. */
    public static void exigerValide(String lien) {
        if (!estValide(lien)) {
            throw new RegleMetierException(Regle.DONNEE_INVALIDE, "Le lien doit être une adresse web valide.");
        }
    }

    private static boolean estValide(String lien) {
        if (lien == null) {
            return false;
        }
        try {
            URI uri = URI.create(lien.strip());
            boolean web = "https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme());
            return web && uri.getHost() != null && uri.getUserInfo() == null;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
