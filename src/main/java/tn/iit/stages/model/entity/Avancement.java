package tn.iit.stages.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Déclaration d'avancement de l'étudiant sur un livrable. Elle n'est jamais modifiée. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Avancement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "livrable_id", nullable = false)
    private Livrable livrable;

    @Min(0)
    @Max(100)
    @Column(nullable = false)
    private int pourcentage;

    @NotBlank
    @Column(nullable = false, columnDefinition = "TEXT")
    private String commentaire;

    @Column(columnDefinition = "TEXT")
    private String difficultes;

    @Column(nullable = false, updatable = false)
    private LocalDateTime dateDeclaration;

    /** Créée uniquement par {@link Livrable#declarerAvancement}. */
    Avancement(Livrable livrable, int pourcentage, String commentaire, String difficultes, LocalDateTime date) {
        this.livrable = livrable;
        this.pourcentage = pourcentage;
        this.commentaire = commentaire;
        this.difficultes = difficultes;
        this.dateDeclaration = date;
    }

    public boolean estComplet() {
        return pourcentage == 100;
    }
}
