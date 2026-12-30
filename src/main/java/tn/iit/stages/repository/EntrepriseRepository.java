package tn.iit.stages.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.iit.stages.model.entity.Entreprise;

/** Accès aux données des entreprises. */
public interface EntrepriseRepository extends JpaRepository<Entreprise, Long> {

    /** Cherche le terme dans la raison sociale, le secteur ou la ville, sans tenir compte des majuscules. */
    @Query("""
        select e from Entreprise e
        where lower(e.raisonSociale) like lower(concat('%', :terme, '%'))
           or lower(e.secteur) like lower(concat('%', :terme, '%'))
           or lower(e.ville) like lower(concat('%', :terme, '%'))
        """)
    Page<Entreprise> rechercher(@Param("terme") String terme, Pageable pagination);

    boolean existsByEmailContact(String emailContact);

    /** E-mail déjà pris par une autre entreprise, lors d'une modification. */
    boolean existsByEmailContactAndIdNot(String emailContact, Long id);
}
