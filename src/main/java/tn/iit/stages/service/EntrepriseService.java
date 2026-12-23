package tn.iit.stages.service;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import tn.iit.stages.dto.form.EntrepriseForm;
import tn.iit.stages.dto.response.EntrepriseDTO;

public interface EntrepriseService {

    /** Recherche par raison sociale, secteur ou ville. Un terme vide renvoie tout. */
    Page<EntrepriseDTO> rechercher(String terme, Pageable pagination);

    EntrepriseDTO consulter(Long id);

    EntrepriseDTO creer(EntrepriseForm form);

    EntrepriseDTO modifier(Long id, EntrepriseForm form);

    /** Refuse la suppression si l'entreprise est liée à un stage. */
    void supprimer(Long id);

    /** Liste complète et triée, pour les listes de choix. */
    List<EntrepriseDTO> lister();

    /** Vrai si la suppression est impossible à cause d'un stage. */
    boolean estLieAUnStage(Long id);
}
