package tn.iit.stages.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.stages.model.entity.Entreprise;

public interface EntrepriseRepository extends JpaRepository<Entreprise, Long> {

    boolean existsByEmailContact(String emailContact);

    boolean existsByEmailContactAndIdNot(String emailContact, Long id);
}
