package tn.iit.stages.service;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import tn.iit.stages.dto.form.EnseignantForm;
import tn.iit.stages.dto.response.EnseignantDTO;

public interface EnseignantService {

    /** Recherche par nom, e-mail ou département. Un terme vide renvoie tout. */
    Page<EnseignantDTO> rechercher(String terme, Pageable pagination);

    EnseignantDTO consulter(Long id);

    EnseignantDTO creer(EnseignantForm form);

    EnseignantDTO modifier(Long id, EnseignantForm form);

    /** Refuse la suppression si l'enseignant est lié à un stage. */
    void supprimer(Long id);

    /** Liste complète et triée, pour les listes de choix. */
    List<EnseignantDTO> lister();

    /** Vrai si la suppression est impossible à cause d'un stage. */
    boolean estLieAUnStage(Long id);
}
