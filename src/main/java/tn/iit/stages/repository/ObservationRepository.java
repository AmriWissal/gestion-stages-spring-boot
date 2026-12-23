package tn.iit.stages.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.stages.model.entity.Observation;

/** Accès aux données des observations. */
public interface ObservationRepository extends JpaRepository<Observation, Long> {
}
