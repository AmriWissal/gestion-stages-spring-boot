package tn.iit.stages.repository;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.iit.stages.dto.response.NombreParLibelle;
import tn.iit.stages.dto.response.NombreParStatut;
import tn.iit.stages.model.entity.Stage;
import tn.iit.stages.model.enums.StatutStage;

/** Accès aux données des stages. */
public interface StageRepository extends JpaRepository<Stage, Long> {

    /** Charge le stage en bloquant sa ligne, pour que deux écritures simultanées passent l'une après l'autre. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Stage s where s.id = :id")
    Optional<Stage> verrouiller(@Param("id") Long id);

    /** Identifiant du stage en cours de l'étudiant : il en a un au maximum. */
    @Query("""
        select s.id from Stage s
        where s.etudiant.email = :email and s.statut = tn.iit.stages.model.enums.StatutStage.EN_COURS
        """)
    Optional<Long> trouverIdEnCours(@Param("email") String email);

    /** Liste les stages. Un filtre nul est ignoré. Les dossiers liés sont chargés dans la même requête. */
    @EntityGraph(attributePaths = {"etudiant", "entreprise", "encadrant", "etapes"})
    @Query("""
        select s from Stage s
        where (:statut is null or s.statut = :statut)
          and (:entrepriseId is null or s.entreprise.id = :entrepriseId)
          and (:encadrantId is null or s.encadrant.id = :encadrantId)
        order by s.id
        """)
    List<Stage> filtrer(@Param("statut") StatutStage statut, @Param("entrepriseId") Long entrepriseId,
        @Param("encadrantId") Long encadrantId);

    @EntityGraph(attributePaths = {"etudiant", "entreprise", "encadrant", "etapes"})
    List<Stage> findByEncadrantEmailOrderById(String email);

    /** Stages de l'étudiant, du plus récent au plus ancien. */
    List<Stage> findByEtudiantEmailOrderByDateDebutDescIdDesc(String email);

    boolean existsByEtudiantIdAndStatutIn(Long etudiantId, Collection<StatutStage> statuts);

    /** Nombre de stages d'un encadrant, sans compter celui qu'on est en train de lui affecter. */
    long countByEncadrantIdAndStatutInAndIdNot(Long encadrantId, Collection<StatutStage> statuts, Long stageId);

    boolean existsByEncadrantId(Long encadrantId);

    boolean existsByEntrepriseId(Long entrepriseId);

    @Query("select new tn.iit.stages.dto.response.NombreParStatut(s.statut, count(s)) from Stage s group by s.statut")
    List<NombreParStatut> compterParStatut();

    /** Regroupe par identifiant : deux entreprises peuvent porter le même nom. */
    @Query("""
        select new tn.iit.stages.dto.response.NombreParLibelle(e.raisonSociale, count(s))
        from Stage s join s.entreprise e
        group by e.id, e.raisonSociale
        order by count(s) desc, e.raisonSociale
        """)
    List<NombreParLibelle> compterParEntreprise();

    @Query("""
        select new tn.iit.stages.dto.response.NombreParLibelle(concat(e.prenom, ' ', e.nom), count(s))
        from Stage s join s.encadrant e
        group by e.id, e.prenom, e.nom
        order by count(s) desc, e.nom, e.prenom
        """)
    List<NombreParLibelle> compterParEncadrant();
}
