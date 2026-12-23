package tn.iit.stages.model.entity;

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
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tn.iit.stages.exception.Regle;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.model.enums.OrigineReunion;
import tn.iit.stages.model.enums.StatutReunion;

/** Réunion de suivi, planifiée par l'encadrant ou demandée par l'étudiant. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Reunion {

    /** Durée utilisée quand l'encadrant accepte une demande sans la préciser. */
    public static final int DUREE_PAR_DEFAUT = 30;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stage_id", nullable = false)
    private Stage stage;

    @NotBlank
    @Size(max = 255)
    @Column(nullable = false)
    private String objet;

    @Column(columnDefinition = "TEXT")
    private String ordreDuJour;

    @NotNull
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private OrigineReunion origine;

    @NotNull
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private StatutReunion statut;

    /** Renseignée seulement pour une demande de l'étudiant, comme le créneau souhaité. */
    private LocalDateTime dateDemande;

    private LocalDateTime creneauSouhaite;

    /** Vide tant que la demande n'est pas acceptée. */
    private LocalDateTime dateHeure;

    @Min(1)
    @Column(nullable = false)
    private int dureeMinutes = DUREE_PAR_DEFAUT;

    @Size(max = 255)
    private String lieu;

    @Size(max = 2048)
    @Column(length = 2048)
    private String lienVisio;

    @Column(columnDefinition = "TEXT")
    private String motifRefus;

    @Column(columnDefinition = "TEXT")
    private String compteRendu;

    private Reunion(Stage stage, OrigineReunion origine, StatutReunion statut, String objet, String ordreDuJour) {
        this.stage = stage;
        this.origine = origine;
        this.statut = statut;
        this.objet = objet;
        this.ordreDuJour = ordreDuJour;
        stage.getReunions().add(this);
    }

    /** Réunion fixée directement par l'encadrant. */
    public static Reunion planifier(Stage stage, String objet, String ordreDuJour,
            LocalDateTime dateHeure, int dureeMinutes, String lieu, String lienVisio) {
        Reunion reunion = new Reunion(stage, OrigineReunion.ENSEIGNANT, StatutReunion.PLANIFIEE, objet, ordreDuJour);
        reunion.fixerRendezVous(dateHeure, dureeMinutes, lieu, lienVisio);
        return reunion;
    }

    /** Demande de l'étudiant, en attente de la réponse de son encadrant. */
    public static Reunion demander(Stage stage, String objet, String ordreDuJour,
            LocalDateTime creneauSouhaite, LocalDateTime dateDemande) {
        Reunion reunion = new Reunion(stage, OrigineReunion.ETUDIANT, StatutReunion.DEMANDEE, objet, ordreDuJour);
        reunion.creneauSouhaite = creneauSouhaite;
        reunion.dateDemande = dateDemande;
        return reunion;
    }

    public void modifier(String objet, String ordreDuJour, LocalDateTime dateHeure, int dureeMinutes,
            String lieu, String lienVisio) {
        exigerPlanifiee();
        this.objet = objet;
        this.ordreDuJour = ordreDuJour;
        fixerRendezVous(dateHeure, dureeMinutes, lieu, lienVisio);
    }

    /** Accepte la demande : la réunion devient planifiée à la date choisie par l'encadrant. */
    public void accepter(LocalDateTime dateHeure, String lieu, String lienVisio) {
        exigerDemandee();
        fixerRendezVous(dateHeure, DUREE_PAR_DEFAUT, lieu, lienVisio);
        statut = StatutReunion.PLANIFIEE;
    }

    public void refuser(String motif) {
        exigerDemandee();
        if (motif == null || motif.isBlank()) {
            throw new RegleMetierException(Regle.DONNEE_INVALIDE, "Le motif du refus est obligatoire.");
        }
        motifRefus = motif.strip();
        statut = StatutReunion.REFUSEE;
    }

    public void annuler() {
        exigerPlanifiee();
        statut = StatutReunion.ANNULEE;
    }

    /** Clôt la réunion : elle doit avoir déjà commencé. */
    public void enregistrerCompteRendu(String texte, LocalDateTime maintenant) {
        exigerPlanifiee();
        if (dateHeure.isAfter(maintenant)) {
            throw new RegleMetierException(Regle.DATE_INVALIDE, "Cette réunion n'a pas encore eu lieu.");
        }
        if (texte == null || texte.isBlank()) {
            throw new RegleMetierException(Regle.DONNEE_INVALIDE, "Le compte rendu est obligatoire.");
        }
        compteRendu = texte.strip();
        statut = StatutReunion.TENUE;
    }

    public boolean estPlanifiee() {
        return statut == StatutReunion.PLANIFIEE;
    }

    /** Vrai si la réunion occupe une partie du créneau. Deux réunions qui se suivent ne se chevauchent pas. */
    public boolean chevauche(LocalDateTime debut, int duree) {
        LocalDateTime fin = debut.plusMinutes(duree);
        return dateHeure.isBefore(fin) && dateHeure.plusMinutes(dureeMinutes).isAfter(debut);
    }

    private void fixerRendezVous(LocalDateTime dateHeure, int dureeMinutes, String lieu, String lienVisio) {
        this.dateHeure = dateHeure;
        this.dureeMinutes = dureeMinutes;
        this.lieu = lieu;
        this.lienVisio = lienVisio;
    }

    private void exigerPlanifiee() {
        if (!estPlanifiee()) {
            throw new RegleMetierException(Regle.STATUT_INCOMPATIBLE, "Cette réunion n'est plus planifiée.");
        }
    }

    private void exigerDemandee() {
        if (statut != StatutReunion.DEMANDEE) {
            throw new RegleMetierException(Regle.DEMANDE_DEJA_TRAITEE, "Cette demande a déjà été traitée.");
        }
    }
}
