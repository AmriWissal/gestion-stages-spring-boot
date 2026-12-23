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
import tn.iit.stages.dto.form.EntrepriseForm;
import tn.iit.stages.dto.response.EntrepriseDTO;
import tn.iit.stages.exception.DoublonException;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.mapper.EntrepriseMapper;
import tn.iit.stages.model.entity.Emails;
import tn.iit.stages.model.entity.Entreprise;
import tn.iit.stages.repository.EntrepriseRepository;
import tn.iit.stages.repository.StageRepository;
import tn.iit.stages.service.EntrepriseService;

/** Règles de gestion des entreprises : unicité et suppression contrôlée. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EntrepriseServiceImpl implements EntrepriseService {

    /** Tri par défaut : sans lui, une même ligne pourrait apparaître sur deux pages. */
    private static final Sort TRI = Sort.by("raisonSociale", "id");

    private final EntrepriseRepository entreprises;
    private final StageRepository stages;
    private final EntrepriseMapper mapper;

    @Override
    public Page<EntrepriseDTO> rechercher(String terme, Pageable pagination) {
        String recherche = terme == null ? "" : terme.strip();
        Pageable paginationTriee = PageRequest.of(pagination.getPageNumber(), pagination.getPageSize(),
            pagination.getSortOr(TRI));
        return entreprises.rechercher(recherche, paginationTriee).map(mapper::versDTO);
    }

    @Override
    public List<EntrepriseDTO> lister() {
        return entreprises.findAll(TRI).stream().map(mapper::versDTO).toList();
    }

    @Override
    public boolean estLieAUnStage(Long id) {
        return stages.existsByEntrepriseId(id);
    }

    @Override
    public EntrepriseDTO consulter(Long id) {
        return mapper.versDTO(trouver(id));
    }

    @Override
    @Transactional
    public EntrepriseDTO creer(EntrepriseForm form) {
        verifierEmailLibre(form.emailContact(), null);

        Entreprise entreprise = new Entreprise();
        mapper.appliquer(form, entreprise);
        return mapper.versDTO(entreprises.saveAndFlush(entreprise));
    }

    @Override
    @Transactional
    public EntrepriseDTO modifier(Long id, EntrepriseForm form) {
        Entreprise entreprise = trouver(id);
        // Contrôles avant toute modification : Hibernate enregistrerait sinon l'entité trop tôt
        verifierEmailLibre(form.emailContact(), id);

        mapper.appliquer(form, entreprise);
        return mapper.versDTO(entreprises.saveAndFlush(entreprise));
    }

    @Override
    @Transactional
    public void supprimer(Long id) {
        Entreprise entreprise = trouver(id);
        try {
            entreprises.delete(entreprise);
            // Exécute la suppression maintenant, pour intercepter ici le refus de la base
            entreprises.flush();
        } catch (DataIntegrityViolationException ex) {
            // Une clé étrangère pointe encore sur ce dossier
            throw new RegleMetierException("Cette entreprise est liée à un stage.");
        }
    }

    private Entreprise trouver(Long id) {
        return entreprises.findById(id)
            .orElseThrow(() -> new RessourceIntrouvableException("Entreprise introuvable."));
    }

    /** Vérifie que l'e-mail est libre, parmi les entreprises. L'id est nul lors d'une création. */
    private void verifierEmailLibre(String saisi, Long id) {
        String email = Emails.normaliser(saisi);
        boolean pris = id == null
            ? entreprises.existsByEmailContact(email)
            : entreprises.existsByEmailContactAndIdNot(email, id);
        if (pris) {
            throw new DoublonException("emailContact", "Cette adresse e-mail est déjà utilisée.");
        }
    }
}
