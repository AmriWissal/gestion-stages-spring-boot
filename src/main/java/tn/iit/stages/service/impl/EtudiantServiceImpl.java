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

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EtudiantServiceImpl implements EtudiantService {

    private static final Sort TRI = Sort.by("nom", "prenom", "id");

    private final EtudiantRepository etudiants;
    private final UtilisateurRepository utilisateurs;
    private final MotDePasseService motsDePasse;
    private final EtudiantMapper mapper;

    @Override
    public Page<EtudiantDTO> rechercher(String terme, Pageable pagination) {
        Pageable triee = PageRequest.of(pagination.getPageNumber(), pagination.getPageSize(),
            pagination.getSortOr(TRI));
        return etudiants.rechercher(terme == null ? "" : terme.strip(), triee).map(mapper::versDTO);
    }

    @Override
    public EtudiantDTO consulter(Long id) {
        return mapper.versDTO(trouver(id));
    }

    @Override
    @Transactional
    public EtudiantDTO creer(EtudiantForm form) {
        String email = Emails.normaliser(form.email());
        if (utilisateurs.existsByEmail(email)) {
            throw emailPris();
        }
        if (etudiants.existsByMatricule(form.matricule().strip())) {
            throw matriculePris();
        }
        Etudiant etudiant = new Etudiant();
        mapper.appliquer(form, etudiant);
        etudiant.setMotDePasse(motsDePasse.hacher(form.motDePasse()));
        return mapper.versDTO(etudiants.saveAndFlush(etudiant));
    }

    @Override
    @Transactional
    public EtudiantDTO modifier(Long id, EtudiantForm form) {
        Etudiant etudiant = trouver(id);
        String email = Emails.normaliser(form.email());
        if (utilisateurs.existsByEmailAndIdNot(email, id)) {
            throw emailPris();
        }
        if (etudiants.existsByMatriculeAndIdNot(form.matricule().strip(), id)) {
            throw matriculePris();
        }
        mapper.appliquer(form, etudiant);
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
            etudiants.flush();
        } catch (DataIntegrityViolationException ex) {
            // La base refuse : une clé étrangère de stage pointe encore sur ce dossier
            throw new RegleMetierException("Cet étudiant est lié à un stage.");
        }
    }

    private Etudiant trouver(Long id) {
        return etudiants.findById(id)
            .orElseThrow(() -> new RessourceIntrouvableException("Étudiant introuvable."));
    }

    private static DoublonException emailPris() {
        return new DoublonException("email", "Cette adresse e-mail est déjà utilisée.");
    }

    private static DoublonException matriculePris() {
        return new DoublonException("matricule", "Ce matricule existe déjà.");
    }
}
