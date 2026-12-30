package tn.iit.stages.model.entity;

import java.util.Locale;

/** Forme unique des adresses e-mail, à utiliser aussi avant une recherche. */
public final class Emails {

    private Emails() {
    }

    public static String normaliser(String email) {
        return email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }
}
