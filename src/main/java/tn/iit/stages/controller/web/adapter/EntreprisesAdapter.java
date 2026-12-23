package tn.iit.stages.controller.web.adapter;

import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import tn.iit.stages.controller.web.admin.EntreprisesVue;
import tn.iit.stages.dto.form.EntrepriseForm;
import tn.iit.stages.dto.response.EntrepriseDTO;
import tn.iit.stages.exception.DoublonException;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.service.EntrepriseService;

/** Relie les pages d'administration à {@link EntrepriseService}. */
@Component
@RequiredArgsConstructor
public class EntreprisesAdapter implements EntreprisesVue {

    private final EntrepriseService service;

    @Override
    public Page<Fiche> rechercher(String terme, Pageable pagination) {
        return service.rechercher(terme, pagination).map(this::versFiche);
    }

    @Override
    public Optional<Fiche> lire(long id) {
        try {
            return Optional.of(versFiche(service.consulter(id)));
        } catch (RessourceIntrouvableException ex) {
            return Optional.empty();
        }
    }

    @Override
    public Resultat creer(Saisie s) {
        return executer(() -> service.creer(versForm(s)));
    }

    @Override
    public Resultat modifier(long id, Saisie s) {
        return executer(() -> service.modifier(id, versForm(s)));
    }

    @Override
    public Resultat supprimer(long id) {
        try {
            service.supprimer(id);
            return Resultat.OK;
        } catch (RessourceIntrouvableException ex) {
            return Resultat.ABSENT;
        } catch (RegleMetierException ex) {
            return Resultat.LIE_AU_STAGE;
        }
    }

    private Resultat executer(Runnable operation) {
        try {
            operation.run();
            return Resultat.OK;
        } catch (DoublonException ex) {
            return Resultat.EMAIL_PRIS;
        } catch (RessourceIntrouvableException ex) {
            return Resultat.ABSENT;
        } catch (RegleMetierException | DataIntegrityViolationException ex) {
            return Resultat.REFUS;
        }
    }

    private EntrepriseForm versForm(Saisie s) {
        return new EntrepriseForm(s.raisonSociale(), s.secteur(), s.adresse(), s.ville(), s.emailContact(), s.telephone(), s.tuteurNom(), s.tuteurEmail());
    }

    private Fiche versFiche(EntrepriseDTO d) {
        // TODO #12 : renseigner lieAuStage quand Stage existera
        return new Fiche(d.id(), d.raisonSociale(), d.secteur(), d.adresse(), d.ville(), d.emailContact(), d.telephone(), d.tuteurNom(), d.tuteurEmail(), false);
    }
}
