package tn.iit.stages.mapper;

/** Nettoyage des champs facultatifs. */
final class Textes {

    private Textes() {
    }

    static String videEnNull(String texte) {
        return texte == null || texte.isBlank() ? null : texte.strip();
    }
}
