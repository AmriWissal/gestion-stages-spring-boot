package tn.iit.stages.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.iit.stages.model.entity.Reunion;
import tn.iit.stages.model.enums.StatutReunion;

/** Accès aux données des réunions et des demandes de réunion. */
public interface ReunionRepository extends JpaRepository<Reunion, Long> {

    @Query("select r.stage.id from Reunion r where r.id = :id")
    Optional<Long> trouverStageId(@Param("id") Long id);

    /** Demandes auxquelles l'encadrant doit répondre, de la plus ancienne à la plus récente. */
    @Query("""
        select r from Reunion r join fetch r.stage s join fetch s.etudiant
        where s.encadrant.email = :email
          and s.statut = tn.iit.stages.model.enums.StatutStage.EN_COURS
          and r.statut = tn.iit.stages.model.enums.StatutReunion.DEMANDEE
        order by r.dateDemande, r.id
        """)
    List<Reunion> demandesEnAttente(@Param("email") String email);

    boolean existsByStageIdAndStatut(Long stageId, StatutReunion statut);

    /** Réunions planifiées de l'encadrant qui commencent dans l'intervalle, tous stages confondus. */
    @Query("""
        select r from Reunion r
        where r.stage.encadrant.id = :encadrantId
          and r.statut = tn.iit.stages.model.enums.StatutReunion.PLANIFIEE
          and r.dateHeure > :debut and r.dateHeure < :fin
        """)
    List<Reunion> planifieesEntre(@Param("encadrantId") Long encadrantId, @Param("debut") LocalDateTime debut,
        @Param("fin") LocalDateTime fin);

    /** Réunions planifiées ou tenues dans l'intervalle, fin exclue. */
    @Query("""
        select count(r) from Reunion r
        where r.statut in (tn.iit.stages.model.enums.StatutReunion.PLANIFIEE,
                           tn.iit.stages.model.enums.StatutReunion.TENUE)
          and r.dateHeure >= :debut and r.dateHeure < :fin
        """)
    long compterEntre(@Param("debut") LocalDateTime debut, @Param("fin") LocalDateTime fin);
}
