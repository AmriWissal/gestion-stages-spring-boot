package tn.iit.stages.repository;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.iit.stages.model.entity.Etudiant;

public interface EtudiantRepository extends JpaRepository<Etudiant, Long> {

    @Query("""
        select e from Etudiant e
        where lower(e.matricule) like lower(concat('%', :terme, '%'))
           or lower(e.email) like lower(concat('%', :terme, '%'))
           or lower(concat(e.prenom, ' ', e.nom)) like lower(concat('%', :terme, '%'))
           or lower(concat(e.nom, ' ', e.prenom)) like lower(concat('%', :terme, '%'))
        """)
    Page<Etudiant> rechercher(@Param("terme") String terme, Pageable pagination);

    Optional<Etudiant> findByEmail(String email);

    boolean existsByMatricule(String matricule);

    boolean existsByMatriculeAndIdNot(String matricule, Long id);
}
