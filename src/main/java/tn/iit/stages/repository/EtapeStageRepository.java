package tn.iit.stages.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.iit.stages.dto.response.EtapesValidees;
import tn.iit.stages.model.entity.EtapeStage;

/** Accès aux données des étapes. */
public interface EtapeStageRepository extends JpaRepository<EtapeStage, Long> {

    @Query("select e.stage.id from EtapeStage e where e.id = :id")
    Optional<Long> trouverStageId(@Param("id") Long id);

    /** Compte les étapes validées et le total, sans les stages annulés. */
    @Query("""
        select new tn.iit.stages.dto.response.EtapesValidees(
            coalesce(sum(case when e.statut = tn.iit.stages.model.enums.StatutEtape.VALIDEE then 1 else 0 end), 0),
            count(e))
        from EtapeStage e
        where e.stage.statut <> tn.iit.stages.model.enums.StatutStage.ANNULE
        """)
    EtapesValidees compterValidees();
}
