package tn.iit.stages.repository;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.iit.stages.model.entity.Enseignant;

public interface EnseignantRepository extends JpaRepository<Enseignant, Long> {

    @Query("""
        select e from Enseignant e
        where lower(e.email) like lower(concat('%', :terme, '%'))
           or lower(e.departement) like lower(concat('%', :terme, '%'))
           or lower(concat(e.prenom, ' ', e.nom)) like lower(concat('%', :terme, '%'))
           or lower(concat(e.nom, ' ', e.prenom)) like lower(concat('%', :terme, '%'))
        """)
    Page<Enseignant> rechercher(@Param("terme") String terme, Pageable pagination);

    Optional<Enseignant> findByEmail(String email);
}
