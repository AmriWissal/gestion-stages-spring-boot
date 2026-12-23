package tn.iit.stages.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.iit.stages.model.entity.Livrable;

/** Accès aux données des livrables. */
public interface LivrableRepository extends JpaRepository<Livrable, Long> {

    @Query("select l.stage.id from Livrable l where l.id = :id")
    Optional<Long> trouverStageId(@Param("id") Long id);
}
