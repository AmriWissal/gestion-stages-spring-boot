package tn.iit.stages.mapper;

/** Nettoyage des champs facultatifs. */
public final class Textes {

    private Textes() {
    }

    public static String videEnNull(String texte) {
        return texte == null || texte.isBlank() ? null : texte.strip();
    }
}
