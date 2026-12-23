package tn.iit.stages.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.stages.model.entity.Administrateur;

public interface AdministrateurRepository extends JpaRepository<Administrateur, Long> {
}
