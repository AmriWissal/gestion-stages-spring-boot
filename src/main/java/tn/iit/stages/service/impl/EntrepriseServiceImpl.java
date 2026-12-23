package tn.iit.stages.service.impl;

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
import tn.iit.stages.service.EntrepriseService;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EntrepriseServiceImpl implements EntrepriseService {

    private static final Sort TRI = Sort.by("raisonSociale", "id");

    private final EntrepriseRepository entreprises;
    private final EntrepriseMapper mapper;

    @Override
    public Page<EntrepriseDTO> rechercher(String terme, Pageable pagination) {
        Pageable triee = PageRequest.of(pagination.getPageNumber(), pagination.getPageSize(),
            pagination.getSortOr(TRI));
        return entreprises.rechercher(terme == null ? "" : terme.strip(), triee).map(mapper::versDTO);
    }

    @Override
    public EntrepriseDTO consulter(Long id) {
        return mapper.versDTO(trouver(id));
    }

    @Override
    @Transactional
    public EntrepriseDTO creer(EntrepriseForm form) {
        String email = Emails.normaliser(form.emailContact());
        if (entreprises.existsByEmailContact(email)) {
            throw emailPris();
        }
        Entreprise entreprise = new Entreprise();
        mapper.appliquer(form, entreprise);
        return mapper.versDTO(entreprises.saveAndFlush(entreprise));
    }

    @Override
    @Transactional
    public EntrepriseDTO modifier(Long id, EntrepriseForm form) {
        Entreprise entreprise = trouver(id);
        String email = Emails.normaliser(form.emailContact());
        if (entreprises.existsByEmailContactAndIdNot(email, id)) {
            throw emailPris();
        }
        mapper.appliquer(form, entreprise);
        return mapper.versDTO(entreprises.saveAndFlush(entreprise));
    }

    @Override
    @Transactional
    public void supprimer(Long id) {
        Entreprise entreprise = trouver(id);
        try {
            entreprises.delete(entreprise);
            entreprises.flush();
        } catch (DataIntegrityViolationException ex) {
            // La base refuse : une clé étrangère de stage pointe encore sur ce dossier
            throw new RegleMetierException("Cette entreprise est liée à un stage.");
        }
    }

    private Entreprise trouver(Long id) {
        return entreprises.findById(id)
            .orElseThrow(() -> new RessourceIntrouvableException("Entreprise introuvable."));
    }

    private static DoublonException emailPris() {
        return new DoublonException("emailContact", "Cette adresse e-mail est déjà utilisée.");
    }
}
