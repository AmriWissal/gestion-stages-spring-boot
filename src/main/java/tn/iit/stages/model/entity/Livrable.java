package tn.iit.stages.model.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.iit.stages.exception.Regle;
import tn.iit.stages.exception.RegleMetierException;

/** Production de l'étudiant, enregistrée sous forme de lien. */
@Entity
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Livrable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter(AccessLevel.NONE)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stage_id", nullable = false)
    @Setter(AccessLevel.NONE)
    private Stage stage;

    /** Étape que le livrable justifie, facultative. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "etape_id")
    private EtapeStage etape;

    @NotBlank
    @Size(max = 255)
    @Column(nullable = false)
    private String titre;

    @NotBlank
    @Size(max = 2048)
    @Column(nullable = false, length = 2048)
    private String url;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, updatable = false)
    @Setter(AccessLevel.NONE)
    private LocalDateTime dateDepot;

    /** Historique, de la plus ancienne déclaration à la plus récente. */
    @OneToMany(mappedBy = "livrable", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    @Setter(AccessLevel.NONE)
    private List<Avancement> avancements = new ArrayList<>();

    public Livrable(Stage stage, LocalDateTime dateDepot) {
        this.stage = stage;
        this.dateDepot = dateDepot;
        stage.getLivrables().add(this);
    }

    /** Ajoute une déclaration à l'historique. Le pourcentage ne peut pas diminuer. */
    public Avancement declarerAvancement(int pourcentage, String commentaire, String difficultes, LocalDateTime date) {
        if (pourcentage < 0 || pourcentage > 100) {
            throw new RegleMetierException(Regle.DONNEE_INVALIDE, "Le pourcentage doit être compris entre 0 et 100.");
        }
        if (pourcentage < getPourcentageCourant()) {
            throw new RegleMetierException(Regle.DONNEE_INVALIDE,
                "Le pourcentage ne peut pas être inférieur à " + getPourcentageCourant() + " %.");
        }
        Avancement avancement = new Avancement(this, pourcentage, commentaire, difficultes, date);
        avancements.add(avancement);
        return avancement;
    }

    /** Pourcentage de la dernière déclaration, ou 0 s'il n'y en a pas. */
    public int getPourcentageCourant() {
        return avancements.isEmpty() ? 0 : avancements.getLast().getPourcentage();
    }
}
