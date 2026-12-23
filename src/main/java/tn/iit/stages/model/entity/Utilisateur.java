package tn.iit.stages.model.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.Locale;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tn.iit.stages.model.enums.Role;

/** Compte commun à tous les rôles. Chaque rôle a sa propre table (héritage JOINED). */
@Entity
@Inheritance(strategy = InheritanceType.JOINED)
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter(AccessLevel.NONE)
    private Long id;

    @NotBlank
    @Size(max = 254)
    @Column(nullable = false, length = 254)
    private String nom;

    @NotBlank
    @Size(max = 254)
    @Column(nullable = false, length = 254)
    private String prenom;

    /** Identifiant de connexion, toujours enregistré en minuscules. */
    @NotBlank
    @Email
    @Size(max = 254)
    @Column(nullable = false, unique = true, length = 254)
    private String email;

    /** Hachage du mot de passe, jamais le mot de passe en clair. */
    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String motDePasse;

    @Size(max = 254)
    @Column(length = 254)
    private String telephone;

    /** Fixé par la sous-classe, donc non modifiable. */
    @NotNull
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, updatable = false, length = 20)
    @Setter(AccessLevel.NONE)
    private Role role;

    @Column(nullable = false)
    @Setter(AccessLevel.NONE)
    private boolean actif = true;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    @Setter(AccessLevel.NONE)
    private LocalDateTime dateCreation;

    protected Utilisateur(Role role) {
        this.role = role;
    }

    public void setEmail(String email) {
        this.email = email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }

    public String getNomComplet() {
        return prenom + " " + nom;
    }

    public void desactiver() {
        actif = false;
    }
}
