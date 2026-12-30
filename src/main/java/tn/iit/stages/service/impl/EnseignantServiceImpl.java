package tn.iit.stages.service.impl;

import java.util.List;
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
import tn.iit.stages.repository.StageRepository;
import tn.iit.stages.repository.UtilisateurRepository;
import tn.iit.stages.service.EnseignantService;
import tn.iit.stages.service.MotDePasseService;

/** Règles de gestion des enseignants : unicité, mot de passe et suppression contrôlée. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EnseignantServiceImpl implements EnseignantService {

    /** Tri par défaut : sans lui, une même ligne pourrait apparaître sur deux pages. */
    private static final Sort TRI = Sort.by("nom", "prenom", "id");

    private final EnseignantRepository enseignants;
    private final UtilisateurRepository utilisateurs;
    private final MotDePasseService motsDePasse;
    private final StageRepository stages;
    private final EnseignantMapper mapper;

    @Override
    public Page<EnseignantDTO> rechercher(String terme, Pageable pagination) {
        String recherche = terme == null ? "" : terme.strip();
        Pageable paginationTriee = PageRequest.of(pagination.getPageNumber(), pagination.getPageSize(),
            pagination.getSortOr(TRI));
        return enseignants.rechercher(recherche, paginationTriee).map(mapper::versDTO);
    }

    @Override
    public List<EnseignantDTO> lister() {
        return enseignants.findAll(TRI).stream().map(mapper::versDTO).toList();
    }

    @Override
    public boolean estLieAUnStage(Long id) {
        return stages.existsByEncadrantId(id);
    }

    @Override
    public EnseignantDTO consulter(Long id) {
        return mapper.versDTO(trouver(id));
    }

    @Override
    @Transactional
    public EnseignantDTO creer(EnseignantForm form) {
        verifierEmailLibre(form.email(), null);

        Enseignant enseignant = new Enseignant();
        mapper.appliquer(form, enseignant);
        enseignant.setMotDePasse(motsDePasse.hacher(form.motDePasse()));
        return mapper.versDTO(enseignants.saveAndFlush(enseignant));
    }

    @Override
    @Transactional
    public EnseignantDTO modifier(Long id, EnseignantForm form) {
        Enseignant enseignant = trouver(id);
        // Contrôles avant toute modification : Hibernate enregistrerait sinon l'entité trop tôt
        verifierEmailLibre(form.email(), id);

        mapper.appliquer(form, enseignant);
        // Un mot de passe vide signifie « garder l'ancien »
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
            // Exécute la suppression maintenant, pour intercepter ici le refus de la base
            enseignants.flush();
        } catch (DataIntegrityViolationException ex) {
            // Une clé étrangère pointe encore sur ce dossier
            throw new RegleMetierException("Cet enseignant est lié à un stage.");
        }
    }

    private Enseignant trouver(Long id) {
        return enseignants.findById(id)
            .orElseThrow(() -> new RessourceIntrouvableException("Enseignant introuvable."));
    }

    /** Vérifie que l'e-mail est libre, tous rôles confondus. L'id est nul lors d'une création. */
    private void verifierEmailLibre(String saisi, Long id) {
        String email = Emails.normaliser(saisi);
        boolean pris = id == null
            ? utilisateurs.existsByEmail(email)
            : utilisateurs.existsByEmailAndIdNot(email, id);
        if (pris) {
            throw new DoublonException("email", "Cette adresse e-mail est déjà utilisée.");
        }
    }
}
