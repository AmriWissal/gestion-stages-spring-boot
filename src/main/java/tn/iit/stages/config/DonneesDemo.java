package tn.iit.stages.config;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.model.entity.Administrateur;
import tn.iit.stages.model.entity.Enseignant;
import tn.iit.stages.model.entity.Entreprise;
import tn.iit.stages.model.entity.Etudiant;
import tn.iit.stages.model.entity.Livrable;
import tn.iit.stages.model.entity.Observation;
import tn.iit.stages.model.entity.Reunion;
import tn.iit.stages.model.entity.Stage;
import tn.iit.stages.model.entity.Utilisateur;
import tn.iit.stages.model.enums.TypeObservation;
import tn.iit.stages.repository.EntrepriseRepository;
import tn.iit.stages.repository.StageRepository;
import tn.iit.stages.repository.UtilisateurRepository;

/**
 * Crée une seule fois les données de démonstration, au premier démarrage.
 * Les dates partent du jour de création : les stages en cours restent réalistes.
 */
@Component
@Profile({"dev", "demo"})
@RequiredArgsConstructor
public class DonneesDemo implements CommandLineRunner {

    private static final String EMAIL_ADMIN = "admin@iit.tn";

    private final UtilisateurRepository utilisateurs;
    private final EntrepriseRepository entreprises;
    private final StageRepository stages;
    private final PasswordEncoder encodeur;
    private final Clock horloge;

    @Value("${gestion.demo.mot-de-passe}")
    private String motDePasse;

    @Override
    @Transactional
    public void run(String... args) {
        // L'administrateur sert de témoin : s'il existe, les données ont déjà été créées
        if (utilisateurs.existsByEmail(EMAIL_ADMIN)) {
            return;
        }
        String hachage = encodeur.encode(motDePasse);
        // 10 h, pour que les réunions tombent à une heure de travail
        LocalDateTime maintenant = LocalDate.now(horloge).atTime(10, 0);

        creerAdministrateur(hachage);
        List<Enseignant> profs = creerEnseignants(hachage);
        List<Etudiant> etudiants = creerEtudiants(hachage);
        List<Entreprise> societes = creerEntreprises();
        creerStages(profs, etudiants, societes, maintenant);
    }

    private void creerAdministrateur(String hachage) {
        Administrateur admin = remplir(new Administrateur(), "Leïla", "Mansour", EMAIL_ADMIN, hachage);
        admin.setFonction("Responsable des stages");
        utilisateurs.save(admin);
    }

    private List<Enseignant> creerEnseignants(String hachage) {
        return List.of(
            enseignant("Sami", "Karray", "Maître assistant", "Génie logiciel", hachage),
            enseignant("Nadia", "Jaziri", "Maître de conférences", "Science des données", hachage),
            enseignant("Hatem", "Zouari", "Assistant", "Réseaux et sécurité", hachage));
    }

    private Enseignant enseignant(String prenom, String nom, String grade, String specialite, String hachage) {
        Enseignant enseignant = remplir(new Enseignant(), prenom, nom, adresse(prenom, nom), hachage);
        enseignant.setGrade(grade);
        enseignant.setSpecialite(specialite);
        enseignant.setDepartement("Informatique");
        return utilisateurs.save(enseignant);
    }

    private List<Etudiant> creerEtudiants(String hachage) {
        return List.of(
            etudiant(1, "Ines", "Haddad", hachage),
            etudiant(2, "Omar", "Trabelsi", hachage),
            etudiant(3, "Salma", "Gharbi", hachage),
            etudiant(4, "Youssef", "Mejri", hachage),
            etudiant(5, "Amal", "Rekik", hachage),
            etudiant(6, "Karim", "Louati", hachage),
            etudiant(7, "Rania", "Chaabane", hachage),
            etudiant(8, "Mehdi", "Fourati", hachage));
    }

    private Etudiant etudiant(int numero, String prenom, String nom, String hachage) {
        Etudiant etudiant = remplir(new Etudiant(), prenom, nom, adresse(prenom, nom), hachage);
        etudiant.setMatricule("IIT-2026-%03d".formatted(numero));
        etudiant.setNiveau("3e année");
        etudiant.setFiliere("Génie logiciel");
        return utilisateurs.save(etudiant);
    }

    private List<Entreprise> creerEntreprises() {
        return List.of(
            entreprise("Medina Logiciels", "Développement web", "Sfax", "medina", "Walid Sassi"),
            entreprise("Carthage Data", "Analyse de données", "Tunis", "carthage-data", "Olfa Riahi"),
            entreprise("Sahel Réseaux", "Télécommunications", "Sousse", "sahel-reseaux", "Anis Baccar"),
            entreprise("Olivier Santé", "Santé numérique", "Sfax", "olivier-sante", "Mouna Ellouze"));
    }

    private Entreprise entreprise(String nom, String secteur, String ville, String domaine, String tuteur) {
        Entreprise entreprise = new Entreprise();
        entreprise.setRaisonSociale(nom);
        entreprise.setSecteur(secteur);
        entreprise.setVille(ville);
        // Le domaine « .example » est réservé aux exemples : aucun message ne peut partir
        entreprise.setEmailContact("contact@" + domaine + ".example");
        entreprise.setTuteurNom(tuteur);
        entreprise.setTuteurEmail("tuteur@" + domaine + ".example");
        return entreprises.save(entreprise);
    }

    /** Sept stages couvrent tous les statuts. Le huitième étudiant reste sans stage. */
    private void creerStages(List<Enseignant> profs, List<Etudiant> etudiants, List<Entreprise> societes,
            LocalDateTime maintenant) {
        Enseignant sami = profs.get(0);
        Enseignant nadia = profs.get(1);

        Stage portail = stage(etudiants.get(0), societes.get(0), "Portail de réservation en ligne", maintenant, 45);
        portail.affecterEncadrant(sami);
        remplirStageDetaille(portail, maintenant);

        Stage tableauDeBord = stage(etudiants.get(1), societes.get(1), "Tableau de bord des ventes", maintenant, 30);
        tableauDeBord.affecterEncadrant(sami);
        tableauDeBord.getEtapes().getFirst().declarer();
        Reunion.planifier(tableauDeBord, "Point sur la conception", "Relire le modèle de données",
            maintenant.plusDays(5), 45, null, "https://visio.example/tableau-de-bord");

        Stage supervision = stage(etudiants.get(2), societes.get(2), "Supervision du réseau", maintenant, 20);
        supervision.affecterEncadrant(nadia);

        Stage dossierPatient = stage(etudiants.get(3), societes.get(3), "Dossier patient mobile", maintenant, 60);
        dossierPatient.affecterEncadrant(nadia);
        validerEtapes(dossierPatient, 2, maintenant.minusDays(10));

        stage(etudiants.get(4), societes.get(0), "Automatisation des tests", maintenant, -7);

        Stage termine = stage(etudiants.get(5), societes.get(1), "Prévision de la demande", maintenant, 130);
        termine.affecterEncadrant(sami);
        validerEtapes(termine, termine.getEtapes().size(), maintenant.minusDays(12));
        termine.terminer();

        Stage annule = stage(etudiants.get(6), societes.get(2), "Migration des serveurs", maintenant, 40);
        annule.affecterEncadrant(nadia);
        annule.annuler();
    }

    /** Dossier le plus complet, utile pour la démonstration des deux espaces. */
    private void remplirStageDetaille(Stage stage, LocalDateTime maintenant) {
        validerEtapes(stage, 1, maintenant.minusDays(25));
        stage.getEtapes().get(1).declarer();

        Reunion lancement = Reunion.planifier(stage, "Réunion de lancement", "Présenter le sujet et le planning",
            maintenant.minusDays(40), 60, "Salle B12", null);
        lancement.enregistrerCompteRendu("Le périmètre et le planning sont validés.", maintenant);
        Reunion.planifier(stage, "Revue de la conception", "Relire les maquettes et les diagrammes",
            maintenant.plusDays(3), 30, "Salle B12", null);
        Reunion.demander(stage, "Question sur la sécurité", "Choisir la gestion des sessions",
            maintenant.plusDays(8), maintenant.minusDays(1));

        Observation observation = new Observation(stage, stage.getEncadrant(), TypeObservation.OBSERVATION,
            "Bon démarrage, le besoin est bien compris.", maintenant.minusDays(39));
        observation.setReunion(lancement);
        new Observation(stage, stage.getEncadrant(), TypeObservation.RECOMMANDATION,
            "Écrire les tests en même temps que le code.", maintenant.minusDays(15));

        Livrable rapport = new Livrable(stage, maintenant.minusDays(20));
        rapport.setTitre("Dossier de conception");
        rapport.setUrl("https://documents.example/conception");
        rapport.setEtape(stage.getEtapes().get(1));
        rapport.declarerAvancement(30, "Diagrammes de cas d'utilisation terminés", null, maintenant.minusDays(18));
        rapport.declarerAvancement(60, "Diagramme de classes terminé", "Hésitation sur l'héritage",
            maintenant.minusDays(6));
    }

    private Stage stage(Etudiant etudiant, Entreprise entreprise, String sujet, LocalDateTime maintenant,
            int joursEcoules) {
        LocalDate debut = maintenant.toLocalDate().minusDays(joursEcoules);
        Stage stage = new Stage();
        stage.setEtudiant(etudiant);
        stage.setEntreprise(entreprise);
        stage.setSujet(sujet);
        stage.setDescription("Stage de démonstration : " + sujet.toLowerCase() + ".");
        stage.setDateDebut(debut);
        stage.setDateFin(debut.plusDays(120));
        stage.ajouterEtape("Cadrage du sujet", null, debut.plusDays(30));
        stage.ajouterEtape("Analyse et conception", null, debut.plusDays(60));
        stage.ajouterEtape("Réalisation", null, debut.plusDays(90));
        stage.ajouterEtape("Rapport et soutenance", null, debut.plusDays(120));
        // Les composants ajoutés ensuite sont enregistrés à la fin de la transaction
        return stages.save(stage);
    }

    private static void validerEtapes(Stage stage, int nombre, LocalDateTime date) {
        stage.getEtapes().stream().limit(nombre).forEach(etape -> {
            etape.declarer();
            etape.valider(date);
        });
    }

    private static <T extends Utilisateur> T remplir(T compte, String prenom, String nom, String email,
            String hachage) {
        compte.setPrenom(prenom);
        compte.setNom(nom);
        compte.setEmail(email);
        compte.setMotDePasse(hachage);
        return compte;
    }

    private static String adresse(String prenom, String nom) {
        return prenom + "." + nom + "@iit.tn";
    }
}
