package tn.iit.stages.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.stages.model.entity.Utilisateur;

/** Recherche des comptes, quel que soit leur rôle. */
public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    /** Sert à la connexion. L'e-mail doit être fourni en minuscules. */
    Optional<Utilisateur> findByEmail(String email);

    boolean existsByEmail(String email);

    /** E-mail déjà pris par un autre compte, lors d'une modification. */
    boolean existsByEmailAndIdNot(String email, Long id);
}
