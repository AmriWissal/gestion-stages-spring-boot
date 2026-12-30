package tn.iit.stages.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import tn.iit.stages.dto.form.EtudiantForm;
import tn.iit.stages.dto.response.EtudiantDTO;
import tn.iit.stages.dto.response.EtudiantProfilResponse;

public interface EtudiantService {

    /** Recherche par nom, matricule ou e-mail. Un terme vide renvoie tout. */
    Page<EtudiantDTO> rechercher(String terme, Pageable pagination);

    EtudiantDTO consulter(Long id);

    /** Retourne le profil de l'étudiant authentifié à partir de son e-mail. */
    EtudiantProfilResponse getProfilByEmail(String email);

    EtudiantDTO creer(EtudiantForm form);

    EtudiantDTO modifier(Long id, EtudiantForm form);

    /** Refuse la suppression si l'étudiant est lié à un stage. */
    void supprimer(Long id);
}
