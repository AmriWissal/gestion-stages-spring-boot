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
        // La liste n'affiche pas le lien avec un stage : inutile de le chercher pour chaque ligne
        return service.rechercher(terme, pagination).map(dto -> versFiche(dto, false));
    }

    @Override
    public Optional<Fiche> lire(long id) {
        try {
            return Optional.of(versFiche(service.consulter(id), service.estLieAUnStage(id)));
        } catch (RessourceIntrouvableException ex) {
            return Optional.empty();
        }
    }

    @Override
    public Resultat creer(Saisie saisie) {
        return executer(() -> service.creer(versForm(saisie)));
    }

    @Override
    public Resultat modifier(long id, Saisie saisie) {
        return executer(() -> service.modifier(id, versForm(saisie)));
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

    /** Exécute l'opération et traduit les exceptions métier en résultat pour la page. */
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

    private EntrepriseForm versForm(Saisie saisie) {
        return new EntrepriseForm(
            saisie.raisonSociale(), saisie.secteur(), saisie.adresse(), saisie.ville(),
            saisie.emailContact(), saisie.telephone(), saisie.tuteurNom(), saisie.tuteurEmail());
    }

    private Fiche versFiche(EntrepriseDTO dto, boolean lieAuStage) {
        return new Fiche(
            dto.id(), dto.raisonSociale(), dto.secteur(), dto.adresse(), dto.ville(),
            dto.emailContact(), dto.telephone(), dto.tuteurNom(), dto.tuteurEmail(), lieAuStage);
    }
}
