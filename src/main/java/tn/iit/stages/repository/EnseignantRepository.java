package tn.iit.stages.repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.iit.stages.model.entity.Enseignant;

/** Accès aux données des enseignants. */
public interface EnseignantRepository extends JpaRepository<Enseignant, Long> {

    /** Cherche le terme dans l'e-mail, le département ou le nom complet, sans tenir compte des majuscules. */
    @Query("""
        select e from Enseignant e
        where lower(e.email) like lower(concat('%', :terme, '%'))
           or lower(e.departement) like lower(concat('%', :terme, '%'))
           or lower(concat(e.prenom, ' ', e.nom)) like lower(concat('%', :terme, '%'))
           or lower(concat(e.nom, ' ', e.prenom)) like lower(concat('%', :terme, '%'))
        """)
    Page<Enseignant> rechercher(@Param("terme") String terme, Pageable pagination);

    /** Bloque la ligne de l'enseignant, pour contrôler sa charge et son agenda sans concurrence. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Enseignant e where e.id = :id")
    Optional<Enseignant> verrouiller(@Param("id") Long id);

    Optional<Enseignant> findByEmail(String email);
}
