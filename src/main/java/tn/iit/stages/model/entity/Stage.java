package tn.iit.stages.model.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tn.iit.stages.exception.Regle;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.model.enums.StatutStage;

/** Stage d'un étudiant dans une entreprise. Ses composants sont enregistrés et supprimés avec lui. */
@Entity
@Getter
@Setter
public class Stage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter(AccessLevel.NONE)
    private Long id;

    @NotBlank
    @Size(max = 255)
    @Column(nullable = false)
    private String sujet;

    @Column(columnDefinition = "TEXT")
    private String description;

    @NotNull
    @Column(nullable = false)
    private LocalDate dateDebut;

    @NotNull
    @Column(nullable = false)
    private LocalDate dateFin;

    /** Modifié seulement par les méthodes du cycle de vie. */
    @NotNull
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 30)
    @Setter(AccessLevel.NONE)
    private StatutStage statut = StatutStage.EN_ATTENTE_AFFECTATION;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    @Setter(AccessLevel.NONE)
    private LocalDateTime dateCreation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "etudiant_id", nullable = false)
    private Etudiant etudiant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "entreprise_id", nullable = false)
    private Entreprise entreprise;

    /** Vide tant qu'aucun encadrant n'est affecté. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "encadrant_id")
    @Setter(AccessLevel.NONE)
    private Enseignant encadrant;

    @OneToMany(mappedBy = "stage", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordre")
    @Setter(AccessLevel.NONE)
    private List<EtapeStage> etapes = new ArrayList<>();

    @OneToMany(mappedBy = "stage", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dateHeure, id")
    @Setter(AccessLevel.NONE)
    private List<Reunion> reunions = new ArrayList<>();

    @OneToMany(mappedBy = "stage", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dateCreation desc, id desc")
    @Setter(AccessLevel.NONE)
    private List<Observation> observations = new ArrayList<>();

    @OneToMany(mappedBy = "stage", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dateDepot, id")
    @Setter(AccessLevel.NONE)
    private List<Livrable> livrables = new ArrayList<>();

    /** Ajoute une étape à la suite des autres. */
    public EtapeStage ajouterEtape(String libelle, String description, LocalDate dateEcheance) {
        EtapeStage etape = new EtapeStage(this, etapes.size() + 1, libelle, description, dateEcheance);
        etapes.add(etape);
        return etape;
    }

    /** Affecte ou remplace l'encadrant. Le stage démarre à la première affectation. */
    public void affecterEncadrant(Enseignant enseignant) {
        exigerActif();
        encadrant = enseignant;
        statut = StatutStage.EN_COURS;
    }

    /** Termine le stage, seulement si toutes ses étapes sont validées. */
    public void terminer() {
        exigerEnCours();
        if (!toutesLesEtapesValidees()) {
            throw new RegleMetierException(Regle.STATUT_INCOMPATIBLE, "Toutes les étapes ne sont pas validées.");
        }
        statut = StatutStage.TERMINE;
    }

    /** Annule le stage, ainsi que ses réunions à venir. */
    public void annuler() {
        exigerActif();
        statut = StatutStage.ANNULE;
        reunions.stream().filter(Reunion::estPlanifiee).forEach(Reunion::annuler);
    }

    /** Pourcentage d'étapes validées. */
    public int getTauxAvancement() {
        if (etapes.isEmpty()) {
            return 0;
        }
        long validees = etapes.stream().filter(EtapeStage::estValidee).count();
        return (int) (validees * 100 / etapes.size());
    }

    public boolean toutesLesEtapesValidees() {
        return !etapes.isEmpty() && etapes.stream().allMatch(EtapeStage::estValidee);
    }

    /** Un stage actif occupe son étudiant et son encadrant. */
    public boolean estActif() {
        return StatutStage.ACTIFS.contains(statut);
    }

    public boolean estEncadrePar(String email) {
        return encadrant != null && encadrant.getEmail().equals(Emails.normaliser(email));
    }

    public boolean appartientA(String emailEtudiant) {
        return etudiant.getEmail().equals(Emails.normaliser(emailEtudiant));
    }

    public void exigerActif() {
        if (!estActif()) {
            throw new RegleMetierException(Regle.STATUT_INCOMPATIBLE, "Ce stage est terminé ou annulé.");
        }
    }

    public void exigerEnCours() {
        if (statut != StatutStage.EN_COURS) {
            throw new RegleMetierException(Regle.STATUT_INCOMPATIBLE, "Ce stage n'est pas en cours.");
        }
    }
}
