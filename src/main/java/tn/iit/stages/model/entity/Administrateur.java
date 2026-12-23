package tn.iit.stages.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import tn.iit.stages.model.enums.Role;

/** Administrateur pédagogique. */
@Entity
@Getter
@Setter
public class Administrateur extends Utilisateur {

    @Size(max = 100)
    @Column(length = 100)
    private String fonction;

    public Administrateur() {
        super(Role.ADMIN);
    }
}
