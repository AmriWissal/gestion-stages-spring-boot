package tn.iit.stages.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.stages.model.entity.Enseignant;

public interface EnseignantRepository extends JpaRepository<Enseignant, Long> {

    Optional<Enseignant> findByEmail(String email);
}
