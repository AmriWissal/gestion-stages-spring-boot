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
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tn.iit.stages.model.enums.TypeObservation;

/** Observation ou recommandation écrite par l'encadrant et lue par l'étudiant. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Observation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stage_id", nullable = false)
    private Stage stage;

    /** Conservé même si le stage change d'encadrant. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "auteur_id", nullable = false)
    private Enseignant auteur;

    /** Réunion à l'origine de l'observation, facultative. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reunion_id")
    @Setter
    private Reunion reunion;

    @NotBlank
    @Column(nullable = false, columnDefinition = "TEXT")
    private String contenu;

    @NotNull
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private TypeObservation type;

    @Column(nullable = false, updatable = false)
    private LocalDateTime dateCreation;

    public Observation(Stage stage, Enseignant auteur, TypeObservation type, String contenu, LocalDateTime date) {
        this.stage = stage;
        this.auteur = auteur;
        this.type = type;
        this.contenu = contenu;
        this.dateCreation = date;
        stage.getObservations().add(this);
    }
}
