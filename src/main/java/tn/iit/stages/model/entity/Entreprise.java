package tn.iit.stages.model.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Locale;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

/** Entreprise d'accueil, avec le contact du tuteur. */
@Entity
@Getter
@Setter
public class Entreprise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter(AccessLevel.NONE)
    private Long id;

    @NotBlank
    @Size(max = 254)
    @Column(nullable = false, length = 254)
    private String raisonSociale;

    @Size(max = 254)
    @Column(length = 254)
    private String secteur;

    @Size(max = 254)
    @Column(length = 254)
    private String adresse;

    @NotBlank
    @Size(max = 254)
    @Column(nullable = false, length = 254)
    private String ville;

    /** Toujours enregistré en minuscules. */
    @NotBlank
    @Email
    @Size(max = 254)
    @Column(nullable = false, unique = true, length = 254)
    private String emailContact;

    @Size(max = 254)
    @Column(length = 254)
    private String telephone;

    @Size(max = 254)
    @Column(length = 254)
    private String tuteurNom;

    @Email
    @Size(max = 254)
    @Column(length = 254)
    private String tuteurEmail;

    public void setEmailContact(String emailContact) {
        this.emailContact = emailContact == null ? null : emailContact.strip().toLowerCase(Locale.ROOT);
    }
}
