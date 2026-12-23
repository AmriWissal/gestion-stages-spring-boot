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
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tn.iit.stages.exception.Regle;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.model.enums.StatutEtape;

/** Étape de progression, déclarée par l'étudiant puis validée par son encadrant. */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"stage_id", "ordre"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EtapeStage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stage_id", nullable = false)
    private Stage stage;

    /** Rang dans le stage, à partir de 1. */
    @Min(1)
    @Column(nullable = false)
    private int ordre;

    @NotBlank
    @Size(max = 255)
    @Column(nullable = false)
    private String libelle;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Setter
    private LocalDate dateEcheance;

    @NotNull
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private StatutEtape statut = StatutEtape.A_FAIRE;

    private LocalDateTime dateValidation;

    @Column(columnDefinition = "TEXT")
    private String motifRejet;

    /** Créée uniquement par {@link Stage#ajouterEtape}. */
    EtapeStage(Stage stage, int ordre, String libelle, String description, LocalDate dateEcheance) {
        this.stage = stage;
        this.ordre = ordre;
        this.libelle = libelle;
        this.description = description;
        this.dateEcheance = dateEcheance;
    }

    /** L'étudiant signale que l'étape est faite. Une étape rejetée peut être déclarée de nouveau. */
    public void declarer() {
        if (statut != StatutEtape.A_FAIRE && statut != StatutEtape.REJETEE) {
            throw new RegleMetierException(Regle.STATUT_INCOMPATIBLE,
                "Cette étape est déjà déclarée ou validée.");
        }
        statut = StatutEtape.DECLAREE;
        motifRejet = null;
    }

    public void valider(LocalDateTime date) {
        exigerDeclaree();
        statut = StatutEtape.VALIDEE;
        dateValidation = date;
    }

    /** L'encadrant demande une reprise, en expliquant pourquoi. */
    public void rejeter(String motif) {
        exigerDeclaree();
        if (motif == null || motif.isBlank()) {
            throw new RegleMetierException(Regle.DONNEE_INVALIDE, "Le motif du rejet est obligatoire.");
        }
        statut = StatutEtape.REJETEE;
        motifRejet = motif.strip();
    }

    public boolean estValidee() {
        return statut == StatutEtape.VALIDEE;
    }

    private void exigerDeclaree() {
        if (estValidee()) {
            throw new RegleMetierException(Regle.ETAPE_DEJA_VALIDEE, "Cette étape est déjà validée.");
        }
        if (statut != StatutEtape.DECLAREE) {
            throw new RegleMetierException(Regle.ETAPE_NON_DECLAREE,
                "L'étudiant n'a pas encore déclaré cette étape.");
        }
    }
}
