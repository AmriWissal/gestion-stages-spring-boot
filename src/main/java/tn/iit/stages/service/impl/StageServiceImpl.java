package tn.iit.stages.service.impl;

import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.dto.form.StageForm;
import tn.iit.stages.dto.response.EtudiantDTO;
import tn.iit.stages.dto.response.StageDTO;
import tn.iit.stages.dto.response.StageDetailDTO;
import tn.iit.stages.dto.response.StageEtudiantResponse;
import tn.iit.stages.exception.Regle;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.mapper.EtudiantMapper;
import tn.iit.stages.mapper.StageMapper;
import tn.iit.stages.model.entity.Emails;
import tn.iit.stages.model.entity.Enseignant;
import tn.iit.stages.model.entity.Entreprise;
import tn.iit.stages.model.entity.EtapeStage;
import tn.iit.stages.model.entity.Etudiant;
import tn.iit.stages.model.entity.Stage;
import tn.iit.stages.model.enums.StatutStage;
import tn.iit.stages.repository.EnseignantRepository;
import tn.iit.stages.repository.EntrepriseRepository;
import tn.iit.stages.repository.EtudiantRepository;
import tn.iit.stages.repository.StageRepository;
import tn.iit.stages.service.AccesStage;
import tn.iit.stages.service.StageService;

/** Règles de gestion des stages : un seul stage actif par étudiant, dates et charge des encadrants. */
@Service
@Transactional(readOnly = true)
public class StageServiceImpl implements StageService {

    /** Étapes créées avec chaque stage, dans l'ordre. */
    private static final List<String> ETAPES_PAR_DEFAUT = List.of(
        "Cadrage du sujet", "Analyse et conception", "Réalisation", "Rapport et soutenance");

    private final StageRepository stages;
    private final EtudiantRepository etudiants;
    private final EntrepriseRepository entreprises;
    private final EnseignantRepository enseignants;
    private final AccesStage acces;
    private final StageMapper mapper;
    private final EtudiantMapper etudiantMapper;
    private final int maxStagesParEncadrant;

    public StageServiceImpl(StageRepository stages, EtudiantRepository etudiants,
            EntrepriseRepository entreprises, EnseignantRepository enseignants, AccesStage acces,
            StageMapper mapper, EtudiantMapper etudiantMapper,
            @Value("${gestion.max-stages-par-encadrant}") int maxStagesParEncadrant) {
        this.stages = stages;
        this.etudiants = etudiants;
        this.entreprises = entreprises;
        this.enseignants = enseignants;
        this.acces = acces;
        this.mapper = mapper;
        this.etudiantMapper = etudiantMapper;
        this.maxStagesParEncadrant = maxStagesParEncadrant;
    }

    @Override
    public List<StageDTO> lister(StatutStage statut, Long entrepriseId, Long encadrantId) {
        return stages.filtrer(statut, entrepriseId, encadrantId).stream().map(mapper::versDTO).toList();
    }

    @Override
    public List<StageDTO> listerPourEncadrant(String emailEncadrant) {
        return stages.findByEncadrantEmailOrderById(Emails.normaliser(emailEncadrant)).stream()
            .map(mapper::versDTO).toList();
    }

    @Override
    public StageDetailDTO consulterPourEncadrant(Long stageId, String emailEncadrant) {
        return mapper.versDetail(acces.lirePourEncadrant(stageId, emailEncadrant));
    }

    @Override
    public StageDetailDTO consulterPourEtudiant(String emailEtudiant) {
        return mapper.versDetail(trouverPourEtudiant(emailEtudiant));
    }

    @Override
    public StageEtudiantResponse consulterStagePourEtudiant(String emailEtudiant) {
        return mapper.versStageEtudiantResponse(trouverPourEtudiant(emailEtudiant));
    }

    private Stage trouverPourEtudiant(String emailEtudiant) {
        List<Stage> historique =
            stages.findByEtudiantEmailOrderByDateDebutDescIdDesc(Emails.normaliser(emailEtudiant));
        return historique.stream().filter(Stage::estActif).findFirst()
            .or(() -> historique.stream().findFirst())
            .orElseThrow(() -> new RessourceIntrouvableException(
                "Aucun stage n'est actuellement associé à votre compte."));
    }

    @Override
    public List<EtudiantDTO> etudiantsDisponibles() {
        return etudiants.sansStage(StatutStage.ACTIFS).stream().map(etudiantMapper::versDTO).toList();
    }

    @Override
    @Transactional
    public StageDTO creer(StageForm form) {
        verifierDates(form);
        Etudiant etudiant = etudiants.verrouiller(form.etudiantId())
            .orElseThrow(() -> new RessourceIntrouvableException("Étudiant introuvable."));
        if (stages.existsByEtudiantIdAndStatutIn(etudiant.getId(), StatutStage.ACTIFS)) {
            throw new RegleMetierException(Regle.ETUDIANT_DEJA_EN_STAGE, "Cet étudiant a déjà un stage actif.");
        }

        Stage stage = new Stage();
        stage.setEtudiant(etudiant);
        stage.setEntreprise(trouverEntreprise(form.entrepriseId()));
        mapper.appliquer(form, stage);
        ETAPES_PAR_DEFAUT.forEach(libelle -> stage.ajouterEtape(libelle, null, null));
        repartirEcheances(stage);
        return mapper.versDTO(stages.save(stage));
    }

    @Override
    @Transactional
    public StageDTO modifier(Long stageId, StageForm form) {
        verifierDates(form);
        Stage stage = verrouiller(stageId);
        stage.exigerActif();
        if (!stage.getEtudiant().getId().equals(form.etudiantId())) {
            throw new RegleMetierException(Regle.DONNEE_INVALIDE, "L'étudiant d'un stage ne peut pas changer.");
        }

        stage.setEntreprise(trouverEntreprise(form.entrepriseId()));
        mapper.appliquer(form, stage);
        repartirEcheances(stage);
        return mapper.versDTO(stage);
    }

    @Override
    @Transactional
    public StageDTO affecterEncadrant(Long stageId, Long enseignantId) {
        Stage stage = verrouiller(stageId);
        Enseignant enseignant = enseignants.verrouiller(enseignantId)
            .orElseThrow(() -> new RessourceIntrouvableException("Enseignant introuvable."));

        long autresStages =
            stages.countByEncadrantIdAndStatutInAndIdNot(enseignantId, StatutStage.ACTIFS, stageId);
        if (autresStages >= maxStagesParEncadrant) {
            throw new RegleMetierException(Regle.ENCADRANT_COMPLET,
                "Cet enseignant encadre déjà " + maxStagesParEncadrant + " stages.");
        }
        stage.affecterEncadrant(enseignant);
        return mapper.versDTO(stage);
    }

    @Override
    @Transactional
    public void annuler(Long stageId) {
        verrouiller(stageId).annuler();
    }

    private Stage verrouiller(Long stageId) {
        return stages.verrouiller(stageId)
            .orElseThrow(() -> new RessourceIntrouvableException("Stage introuvable."));
    }

    private Entreprise trouverEntreprise(Long id) {
        return entreprises.findById(id)
            .orElseThrow(() -> new RessourceIntrouvableException("Entreprise introuvable."));
    }

    private static void verifierDates(StageForm form) {
        if (!form.dateFin().isAfter(form.dateDebut())) {
            throw new RegleMetierException(Regle.DATE_INVALIDE, "La date de fin doit suivre la date de début.");
        }
    }

    /** Répartit les échéances sur la durée du stage. Celles des étapes validées ne bougent plus. */
    private static void repartirEcheances(Stage stage) {
        long duree = ChronoUnit.DAYS.between(stage.getDateDebut(), stage.getDateFin());
        int nombre = stage.getEtapes().size();
        for (EtapeStage etape : stage.getEtapes()) {
            if (!etape.estValidee()) {
                etape.setDateEcheance(stage.getDateDebut().plusDays(duree * etape.getOrdre() / nombre));
            }
        }
    }
}
