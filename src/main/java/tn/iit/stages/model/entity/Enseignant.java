package tn.iit.stages.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import tn.iit.stages.model.enums.Role;

/** Enseignant qui encadre des stages. */
@Entity
@Getter
@Setter
public class Enseignant extends Utilisateur {

    @Size(max = 254)
    @Column(length = 254)
    private String grade;

    @Size(max = 254)
    @Column(length = 254)
    private String specialite;

    @Size(max = 254)
    @Column(length = 254)
    private String departement;

    public Enseignant() {
        super(Role.ENSEIGNANT);
    }

    /** Vrai si cet enseignant est l'encadrant du stage. */
    public boolean encadre(Stage stage) {
        return stage.estEncadrePar(getEmail());
    }
}
