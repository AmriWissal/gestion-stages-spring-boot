package tn.iit.stages.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.dto.form.EnseignantForm;
import tn.iit.stages.dto.response.EnseignantDTO;
import tn.iit.stages.exception.DoublonException;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.mapper.EnseignantMapper;
import tn.iit.stages.model.entity.Emails;
import tn.iit.stages.model.entity.Enseignant;
import tn.iit.stages.repository.EnseignantRepository;
import tn.iit.stages.repository.UtilisateurRepository;
import tn.iit.stages.service.EnseignantService;
import tn.iit.stages.service.MotDePasseService;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EnseignantServiceImpl implements EnseignantService {

    private static final Sort TRI = Sort.by("nom", "prenom", "id");

    private final EnseignantRepository enseignants;
    private final UtilisateurRepository utilisateurs;
    private final MotDePasseService motsDePasse;
    private final EnseignantMapper mapper;

    @Override
    public Page<EnseignantDTO> rechercher(String terme, Pageable pagination) {
        Pageable triee = PageRequest.of(pagination.getPageNumber(), pagination.getPageSize(),
            pagination.getSortOr(TRI));
        return enseignants.rechercher(terme == null ? "" : terme.strip(), triee).map(mapper::versDTO);
    }

    @Override
    public EnseignantDTO consulter(Long id) {
        return mapper.versDTO(trouver(id));
    }

    @Override
    @Transactional
    public EnseignantDTO creer(EnseignantForm form) {
        String email = Emails.normaliser(form.email());
        if (utilisateurs.existsByEmail(email)) {
            throw emailPris();
        }
        Enseignant enseignant = new Enseignant();
        mapper.appliquer(form, enseignant);
        enseignant.setMotDePasse(motsDePasse.hacher(form.motDePasse()));
        return mapper.versDTO(enseignants.saveAndFlush(enseignant));
    }

    @Override
    @Transactional
    public EnseignantDTO modifier(Long id, EnseignantForm form) {
        Enseignant enseignant = trouver(id);
        String email = Emails.normaliser(form.email());
        if (utilisateurs.existsByEmailAndIdNot(email, id)) {
            throw emailPris();
        }
        mapper.appliquer(form, enseignant);
        if (form.motDePasse() != null && !form.motDePasse().isBlank()) {
            enseignant.setMotDePasse(motsDePasse.hacher(form.motDePasse()));
        }
        return mapper.versDTO(enseignants.saveAndFlush(enseignant));
    }

    @Override
    @Transactional
    public void supprimer(Long id) {
        Enseignant enseignant = trouver(id);
        try {
            enseignants.delete(enseignant);
            enseignants.flush();
        } catch (DataIntegrityViolationException ex) {
            // La base refuse : une clé étrangère de stage pointe encore sur ce dossier
            throw new RegleMetierException("Cet enseignant est lié à un stage.");
        }
    }

    private Enseignant trouver(Long id) {
        return enseignants.findById(id)
            .orElseThrow(() -> new RessourceIntrouvableException("Enseignant introuvable."));
    }

    private static DoublonException emailPris() {
        return new DoublonException("email", "Cette adresse e-mail est déjà utilisée.");
    }
}
