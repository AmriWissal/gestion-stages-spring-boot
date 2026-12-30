package tn.iit.stages.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.dto.form.EtudiantForm;
import tn.iit.stages.dto.response.EtudiantDTO;
import tn.iit.stages.dto.response.EtudiantProfilResponse;
import tn.iit.stages.exception.DoublonException;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.mapper.EtudiantMapper;
import tn.iit.stages.model.entity.Emails;
import tn.iit.stages.model.entity.Etudiant;
import tn.iit.stages.repository.EtudiantRepository;
import tn.iit.stages.repository.UtilisateurRepository;
import tn.iit.stages.service.EtudiantService;
import tn.iit.stages.service.MotDePasseService;

/** Règles de gestion des étudiants : unicité, mot de passe et suppression contrôlée. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EtudiantServiceImpl implements EtudiantService {

    /** Tri par défaut : sans lui, une même ligne pourrait apparaître sur deux pages. */
    private static final Sort TRI = Sort.by("nom", "prenom", "id");

    private final EtudiantRepository etudiants;
    private final UtilisateurRepository utilisateurs;
    private final MotDePasseService motsDePasse;
    private final EtudiantMapper mapper;

    @Override
    public Page<EtudiantDTO> rechercher(String terme, Pageable pagination) {
        String recherche = terme == null ? "" : terme.strip();
        Pageable paginationTriee = PageRequest.of(pagination.getPageNumber(), pagination.getPageSize(),
            pagination.getSortOr(TRI));
        return etudiants.rechercher(recherche, paginationTriee).map(mapper::versDTO);
    }

    @Override
    public EtudiantDTO consulter(Long id) {
        return mapper.versDTO(trouver(id));
    }

    @Override
    public EtudiantProfilResponse getProfilByEmail(String email) {
        String normalise = Emails.normaliser(email);
        Etudiant etudiant = etudiants.findByEmail(normalise)
            .orElseThrow(() -> new RessourceIntrouvableException("Étudiant introuvable."));
        return mapper.versProfilResponse(etudiant);
    }

    @Override
    @Transactional
    public EtudiantDTO creer(EtudiantForm form) {
        verifierEmailLibre(form.email(), null);
        verifierMatriculeLibre(form.matricule(), null);

        Etudiant etudiant = new Etudiant();
        mapper.appliquer(form, etudiant);
        etudiant.setMotDePasse(motsDePasse.hacher(form.motDePasse()));
        return mapper.versDTO(etudiants.saveAndFlush(etudiant));
    }

    @Override
    @Transactional
    public EtudiantDTO modifier(Long id, EtudiantForm form) {
        Etudiant etudiant = trouver(id);
        // Contrôles avant toute modification : Hibernate enregistrerait sinon l'entité trop tôt
        verifierEmailLibre(form.email(), id);
        verifierMatriculeLibre(form.matricule(), id);

        mapper.appliquer(form, etudiant);
        // Un mot de passe vide signifie « garder l'ancien »
        if (form.motDePasse() != null && !form.motDePasse().isBlank()) {
            etudiant.setMotDePasse(motsDePasse.hacher(form.motDePasse()));
        }
        return mapper.versDTO(etudiants.saveAndFlush(etudiant));
    }

    @Override
    @Transactional
    public void supprimer(Long id) {
        Etudiant etudiant = trouver(id);
        try {
            etudiants.delete(etudiant);
            // Exécute la suppression maintenant, pour intercepter ici le refus de la base
            etudiants.flush();
        } catch (DataIntegrityViolationException ex) {
            // Une clé étrangère pointe encore sur ce dossier
            throw new RegleMetierException("Cet étudiant est lié à un stage.");
        }
    }

    private Etudiant trouver(Long id) {
        return etudiants.findById(id)
            .orElseThrow(() -> new RessourceIntrouvableException("Étudiant introuvable."));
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

    /** Vérifie que le matricule est libre. L'id est nul lors d'une création. */
    private void verifierMatriculeLibre(String saisi, Long id) {
        String matricule = saisi.strip();
        boolean pris = id == null
            ? etudiants.existsByMatricule(matricule)
            : etudiants.existsByMatriculeAndIdNot(matricule, id);
        if (pris) {
            throw new DoublonException("matricule", "Ce matricule existe déjà.");
        }
    }
}
