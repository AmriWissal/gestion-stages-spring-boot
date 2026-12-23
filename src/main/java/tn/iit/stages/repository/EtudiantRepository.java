package tn.iit.stages.repository;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.iit.stages.model.entity.Etudiant;
import tn.iit.stages.model.enums.StatutStage;

/** Accès aux données des étudiants. */
public interface EtudiantRepository extends JpaRepository<Etudiant, Long> {

    /** Cherche le terme dans le matricule, l'e-mail ou le nom complet, sans tenir compte des majuscules. */
    @Query("""
        select e from Etudiant e
        where lower(e.matricule) like lower(concat('%', :terme, '%'))
           or lower(e.email) like lower(concat('%', :terme, '%'))
           or lower(concat(e.prenom, ' ', e.nom)) like lower(concat('%', :terme, '%'))
           or lower(concat(e.nom, ' ', e.prenom)) like lower(concat('%', :terme, '%'))
        """)
    Page<Etudiant> rechercher(@Param("terme") String terme, Pageable pagination);

    /** Bloque la ligne de l'étudiant, pour ne pas lui créer deux stages en même temps. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Etudiant e where e.id = :id")
    Optional<Etudiant> verrouiller(@Param("id") Long id);

    /** Étudiants qui n'ont aucun stage dans l'un des statuts donnés. */
    @Query("""
        select e from Etudiant e
        where not exists (select s.id from Stage s where s.etudiant = e and s.statut in :statuts)
        order by e.nom, e.prenom
        """)
    List<Etudiant> sansStage(@Param("statuts") Collection<StatutStage> statuts);

    @Query("""
        select count(e) from Etudiant e
        where not exists (select s.id from Stage s where s.etudiant = e and s.statut in :statuts)
        """)
    long compterSansStage(@Param("statuts") Collection<StatutStage> statuts);

    Optional<Etudiant> findByEmail(String email);

    boolean existsByMatricule(String matricule);

    /** Matricule déjà pris par un autre étudiant, lors d'une modification. */
    boolean existsByMatriculeAndIdNot(String matricule, Long id);
}
