package tn.iit.stages.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.iit.stages.model.entity.Entreprise;

public interface EntrepriseRepository extends JpaRepository<Entreprise, Long> {

    @Query("""
        select e from Entreprise e
        where lower(e.raisonSociale) like lower(concat('%', :terme, '%'))
           or lower(e.secteur) like lower(concat('%', :terme, '%'))
           or lower(e.ville) like lower(concat('%', :terme, '%'))
        """)
    Page<Entreprise> rechercher(@Param("terme") String terme, Pageable pagination);

    boolean existsByEmailContact(String emailContact);

    boolean existsByEmailContactAndIdNot(String emailContact, Long id);
}
