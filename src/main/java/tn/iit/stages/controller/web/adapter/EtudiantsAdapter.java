package tn.iit.stages.controller.web.adapter;

import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import tn.iit.stages.controller.web.admin.EtudiantsVue;
import tn.iit.stages.dto.form.EtudiantForm;
import tn.iit.stages.dto.response.EtudiantDTO;
import tn.iit.stages.exception.DoublonException;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.service.EtudiantService;

/** Relie les pages d'administration à {@link EtudiantService}. */
@Component
@RequiredArgsConstructor
public class EtudiantsAdapter implements EtudiantsVue {

    private final EtudiantService service;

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
        return executer(() -> service.creer(new EtudiantForm(s.matricule(), s.nom(), s.prenom(), s.email(), null, null, null, s.motDePasse())));
    }

    @Override
    public Resultat modifier(long id, Saisie s) {
        return executer(() -> {
            // La page n'affiche pas ces trois champs : on garde leur valeur actuelle
            EtudiantDTO actuel = service.consulter(id);
            service.modifier(id, new EtudiantForm(s.matricule(), s.nom(), s.prenom(), s.email(),
                actuel.telephone(), actuel.niveau(), actuel.filiere(), s.motDePasse()));
        });
    }

    @Override
    public Resultat supprimer(long id) {
        return executer(() -> service.supprimer(id));
    }

    private Resultat executer(Runnable operation) {
        try {
            operation.run();
            return Resultat.OK;
        } catch (DoublonException ex) {
            return "matricule".equals(ex.getChamp()) ? Resultat.MATRICULE_PRIS : Resultat.EMAIL_PRIS;
        } catch (RessourceIntrouvableException ex) {
            return Resultat.ABSENT;
        } catch (RegleMetierException | DataIntegrityViolationException ex) {
            return Resultat.REFUS;
        }
    }

    private Fiche versFiche(EtudiantDTO d) {
        return new Fiche(d.id(), d.matricule(), d.nom(), d.prenom(), d.email());
    }
}
