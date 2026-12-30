package tn.iit.stages.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import tn.iit.stages.model.enums.Role;

/** Étudiant stagiaire, identifié par son matricule. */
@Entity
@Getter
@Setter
public class Etudiant extends Utilisateur {

    @NotBlank
    @Size(max = 40)
    @Column(nullable = false, unique = true, length = 40)
    private String matricule;

    @Size(max = 50)
    @Column(length = 50)
    private String niveau;

    @Size(max = 100)
    @Column(length = 100)
    private String filiere;

    public Etudiant() {
        super(Role.ETUDIANT);
    }
}
