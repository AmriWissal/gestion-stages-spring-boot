package tn.iit.stages.service.impl;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.dto.form.ReunionForm;
import tn.iit.stages.dto.request.DemandeReunionRequest;
import tn.iit.stages.dto.response.ObservationDTO;
import tn.iit.stages.dto.response.ReunionDTO;
import tn.iit.stages.exception.Regle;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.mapper.SuiviMapper;
import tn.iit.stages.mapper.Textes;
import tn.iit.stages.model.entity.Emails;
import tn.iit.stages.model.entity.EtapeStage;
import tn.iit.stages.model.entity.Observation;
import tn.iit.stages.model.entity.Reunion;
import tn.iit.stages.model.entity.Stage;
import tn.iit.stages.model.enums.StatutReunion;
import tn.iit.stages.model.enums.StatutStage;
import tn.iit.stages.model.enums.TypeObservation;
import tn.iit.stages.repository.EnseignantRepository;
import tn.iit.stages.repository.EtapeStageRepository;
import tn.iit.stages.repository.ObservationRepository;
import tn.iit.stages.repository.ReunionRepository;
import tn.iit.stages.service.AccesStage;
import tn.iit.stages.service.LienWeb;
import tn.iit.stages.service.SuiviService;

/** Règles du suivi : seul l'encadrant du stage agit, et chaque statut suit son cycle de vie. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SuiviServiceImpl implements SuiviService {

    /** Une réunion dure au plus une journée : inutile de chercher des chevauchements plus loin. */
    private static final int DUREE_MAX = 1440;

    private final AccesStage acces;
    private final EtapeStageRepository etapes;
    private final ReunionRepository reunions;
    private final ObservationRepository observations;
    private final EnseignantRepository enseignants;
    private final SuiviMapper mapper;
    private final Clock horloge;

    // ---------------------------------------------------------------- Étapes

    @Override
    public Long trouverStageDeLEtape(Long etapeId, String emailEncadrant) {
        return acces.lirePourEncadrant(stageDeLEtape(etapeId), emailEncadrant).getId();
    }

    @Override
    @Transactional
    public void validerEtape(Long etapeId, String emailEncadrant) {
        Stage stage = acces.verrouillerPourEncadrant(stageDeLEtape(etapeId), emailEncadrant);
        EtapeStage etape = trouverEtape(stage, etapeId);
        // Une étape déjà validée garde son propre message, même si le stage est terminé
        if (!etape.estValidee()) {
            stage.exigerEnCours();
            verifierEtapesPrecedentes(stage, etape);
        }

        etape.valider(maintenant());
        if (stage.toutesLesEtapesValidees()) {
            stage.terminer();
        }
    }

    @Override
    @Transactional
    public void rejeterEtape(Long etapeId, String motif, String emailEncadrant) {
        Stage stage = acces.verrouillerPourEncadrant(stageDeLEtape(etapeId), emailEncadrant);
        stage.exigerEnCours();
        trouverEtape(stage, etapeId).rejeter(motif);
    }

    private Long stageDeLEtape(Long etapeId) {
        return etapes.trouverStageId(etapeId)
            .orElseThrow(() -> new RessourceIntrouvableException("Étape introuvable."));
    }

    private static EtapeStage trouverEtape(Stage stage, Long etapeId) {
        return stage.getEtapes().stream().filter(etape -> etape.getId().equals(etapeId)).findFirst()
            .orElseThrow(() -> new RessourceIntrouvableException("Étape introuvable."));
    }

    private static void verifierEtapesPrecedentes(Stage stage, EtapeStage etape) {
        boolean manquante = stage.getEtapes().stream()
            .anyMatch(autre -> autre.getOrdre() < etape.getOrdre() && !autre.estValidee());
        if (manquante) {
            throw new RegleMetierException(Regle.ETAPE_PRECEDENTE_NON_VALIDEE,
                "Validez d'abord l'étape précédente.");
        }
    }

    // ---------------------------------------------------------- Observations

    @Override
    @Transactional
    public ObservationDTO ajouterObservation(Long stageId, TypeObservation type, String contenu,
            String emailEncadrant) {
        Stage stage = acces.verrouillerPourEncadrant(stageId, emailEncadrant);
        // Une dernière recommandation reste possible quand le stage est terminé
        if (stage.getStatut() == StatutStage.ANNULE) {
            throw new RegleMetierException(Regle.STATUT_INCOMPATIBLE, "Ce stage est annulé.");
        }
        exigerTexte(contenu, "Le contenu de l'observation est obligatoire.");
        Observation observation =
            new Observation(stage, stage.getEncadrant(), type, contenu.strip(), maintenant());
        return mapper.versDTO(observations.save(observation));
    }

    // -------------------------------------------- Réunions de l'encadrant

    @Override
    public List<ReunionDTO> listerReunions(Long stageId, String emailEncadrant) {
        return acces.lirePourEncadrant(stageId, emailEncadrant).getReunions().stream()
            .filter(reunion -> reunion.getStatut() != StatutReunion.DEMANDEE)
            .filter(reunion -> reunion.getStatut() != StatutReunion.REFUSEE)
            .map(mapper::versDTO).toList();
    }

    @Override
    @Transactional
    public ReunionDTO planifierReunion(Long stageId, ReunionForm form, String emailEncadrant) {
        Stage stage = acces.verrouillerPourEncadrant(stageId, emailEncadrant);
        verifierRendezVous(stage, null, form.dateHeure(), form.dureeMinutes(), form.lieu(), form.lienVisio());
        exigerTexte(form.objet(), "L'objet de la réunion est obligatoire.");

        Reunion reunion = Reunion.planifier(stage, form.objet().strip(), Textes.videEnNull(form.ordreDuJour()),
            form.dateHeure(), form.dureeMinutes(),
            Textes.videEnNull(form.lieu()), Textes.videEnNull(form.lienVisio()));
        return mapper.versDTO(reunions.save(reunion));
    }

    @Override
    @Transactional
    public ReunionDTO modifierReunion(Long reunionId, ReunionForm form, String emailEncadrant) {
        Reunion reunion = verrouillerReunion(reunionId, emailEncadrant);
        verifierRendezVous(reunion.getStage(), reunionId, form.dateHeure(), form.dureeMinutes(),
            form.lieu(), form.lienVisio());
        exigerTexte(form.objet(), "L'objet de la réunion est obligatoire.");

        reunion.modifier(form.objet().strip(), Textes.videEnNull(form.ordreDuJour()),
            form.dateHeure(), form.dureeMinutes(),
            Textes.videEnNull(form.lieu()), Textes.videEnNull(form.lienVisio()));
        return mapper.versDTO(reunion);
    }

    @Override
    @Transactional
    public void annulerReunion(Long reunionId, String emailEncadrant) {
        verrouillerReunion(reunionId, emailEncadrant).annuler();
    }

    @Override
    @Transactional
    public void enregistrerCompteRendu(Long reunionId, String compteRendu, String emailEncadrant) {
        verrouillerReunion(reunionId, emailEncadrant).enregistrerCompteRendu(compteRendu, maintenant());
    }

    // --------------------------------------------- Demandes de l'étudiant

    @Override
    @Transactional
    public ReunionDTO demanderReunion(DemandeReunionRequest demande, String emailEtudiant) {
        Stage stage = acces.verrouillerStageEnCours(emailEtudiant);
        exigerTexte(demande.objet(), "L'objet de la réunion est obligatoire.");
        if (demande.creneauSouhaite() != null) {
            exigerFutur(demande.creneauSouhaite());
        }
        if (reunions.existsByStageIdAndStatut(stage.getId(), StatutReunion.DEMANDEE)) {
            throw new RegleMetierException(Regle.DEMANDE_DEJA_EN_ATTENTE,
                "Une demande de réunion est déjà en attente.");
        }

        Reunion reunion = Reunion.demander(stage, demande.objet().strip(),
            Textes.videEnNull(demande.ordreDuJour()), demande.creneauSouhaite(), maintenant());
        return mapper.versDTO(reunions.save(reunion));
    }

    @Override
    public List<ReunionDTO> listerDemandesEnAttente(String emailEncadrant) {
        return reunions.demandesEnAttente(Emails.normaliser(emailEncadrant)).stream()
            .map(mapper::versDTO).toList();
    }

    @Override
    @Transactional
    public ReunionDTO accepterDemande(Long reunionId, LocalDateTime dateHeure, String lieu, String lienVisio,
            String emailEncadrant) {
        Reunion reunion = verrouillerReunion(reunionId, emailEncadrant);
        // Une demande déjà traitée est signalée avant tout problème de créneau
        if (reunion.getStatut() == StatutReunion.DEMANDEE) {
            verifierRendezVous(reunion.getStage(), reunionId, dateHeure, Reunion.DUREE_PAR_DEFAUT, lieu, lienVisio);
        }
        reunion.accepter(dateHeure, Textes.videEnNull(lieu), Textes.videEnNull(lienVisio));
        return mapper.versDTO(reunion);
    }

    @Override
    @Transactional
    public void refuserDemande(Long reunionId, String motif, String emailEncadrant) {
        verrouillerReunion(reunionId, emailEncadrant).refuser(motif);
    }

    // ------------------------------------------------------------ Contrôles

    private Reunion verrouillerReunion(Long reunionId, String emailEncadrant) {
        Long stageId = reunions.trouverStageId(reunionId)
            .orElseThrow(() -> new RessourceIntrouvableException("Réunion introuvable."));
        acces.verrouillerPourEncadrant(stageId, emailEncadrant);
        // Lue après le verrou, pour voir son dernier statut
        return reunions.findById(reunionId)
            .orElseThrow(() -> new RessourceIntrouvableException("Réunion introuvable."));
    }

    /** Vérifie le stage, la date, le lieu, puis l'agenda de l'encadrant sur tous ses stages. */
    private void verifierRendezVous(Stage stage, Long reunionIgnoree, LocalDateTime dateHeure,
            int dureeMinutes, String lieu, String lienVisio) {
        stage.exigerEnCours();
        exigerFutur(dateHeure);
        if (dureeMinutes < 1 || dureeMinutes > DUREE_MAX) {
            throw new RegleMetierException(Regle.DONNEE_INVALIDE,
                "La durée doit être comprise entre 1 et 1 440 minutes.");
        }
        verifierLieu(lieu, lienVisio);
        verifierAgenda(stage.getEncadrant().getId(), reunionIgnoree, dateHeure, dureeMinutes);
    }

    private static void verifierLieu(String lieu, String lienVisio) {
        String lien = Textes.videEnNull(lienVisio);
        if (Textes.videEnNull(lieu) == null && lien == null) {
            throw new RegleMetierException(Regle.DONNEE_INVALIDE,
                "Indiquez un lieu ou un lien de visioconférence.");
        }
        if (lien != null) {
            LienWeb.exigerValide(lien);
        }
    }

    private void verifierAgenda(Long encadrantId, Long reunionIgnoree, LocalDateTime debut, int duree) {
        // Le verrou évite que deux réunions prennent le même créneau en même temps
        enseignants.verrouiller(encadrantId);
        boolean occupe = reunions
            .planifieesEntre(encadrantId, debut.minusMinutes(DUREE_MAX), debut.plusMinutes(duree)).stream()
            .filter(reunion -> !reunion.getId().equals(reunionIgnoree))
            .anyMatch(reunion -> reunion.chevauche(debut, duree));
        if (occupe) {
            throw new RegleMetierException(Regle.CRENEAU_OCCUPE, "Ce créneau chevauche une autre réunion.");
        }
    }

    private void exigerFutur(LocalDateTime date) {
        if (date == null || !date.isAfter(maintenant())) {
            throw new RegleMetierException(Regle.DATE_INVALIDE, "La date doit être dans le futur.");
        }
    }

    private static void exigerTexte(String texte, String message) {
        if (texte == null || texte.isBlank()) {
            throw new RegleMetierException(Regle.DONNEE_INVALIDE, message);
        }
    }

    private LocalDateTime maintenant() {
        return LocalDateTime.now(horloge);
    }
}
