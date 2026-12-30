# Cahier des charges — Gestion des stages et du suivi des étudiants

> **Projet :** Mini-projet *Architectures logicielles évoluées : Framework Spring*  
> **Établissement :** Institut International de Technologie (IIT) — A.U. 2026/2027  
> **Équipe :** Wissal Amri · Ali Feki · Yessine Ben Ameur  
> **Ticket :** S0-01 (#1) — Document de cadrage commun et base de la Partie 1 du rapport d'architecture.

---

## 1. Contexte et objectifs du projet

### 1.1 Contexte
Dans le cadre de la formation d'ingénieur à l'IIT, les étudiants réalisent des stages en entreprise impliquant trois parties prenantes : l'administration pédagogique, les enseignants encadrants et les étudiants stagiaires. Sans outil centralisé, le suivi des affectations, des réunions, des livrables et des validations d'étapes reste dispersé, ce qui nuit à la traçabilité et au pilotage global.

### 1.2 Objectifs
L'application **Gestion des stages et du suivi des étudiants** vise à couvrir le cycle de vie complet d'un stage universitaire à travers une application **Spring Boot** modulaire et évolutive :

- **Centraliser le référentiel** des étudiants, enseignants encadrants, entreprises d'accueil et stages.
- **Assurer le suivi pédagogique** : étapes de progression, réunions de suivi, observations/recommandations, déclarations d'avancement et dépôt des liens vers les livrables.
- **Mettre en œuvre une architecture MVC hybride (SSR + CSR)** partageant un modèle métier et une persistance uniques :
  - une interface **SSR** (*Server-Side Rendering*, Thymeleaf + Bootstrap) pour les espaces *Administrateur* et *Enseignant* ;
  - une interface **CSR** (*Client-Side Rendering*, JavaScript + API REST JSON) pour l'espace *Étudiant*.
- **Respecter les bonnes pratiques industrielles** : séparation des couches, contrôle d'accès par rôle (RBAC), validation des données, gestion globale des erreurs, tests automatisés (CI GitHub Actions) et déploiement conteneurisé avec Docker Compose.

---

## 2. Acteurs et périmètre fonctionnel

L'application définit **trois acteurs métier**, chacun devant s'authentifier avant d'accéder à son espace :

| Acteur | Rôle Spring Security | Interface | Fonctionnalités principales |
|---|---|---|---|
| **Administrateur pédagogique** | `ROLE_ADMIN` | SSR (Thymeleaf) | Gérer les étudiants, les enseignants et les entreprises d'accueil · Créer les stages et affecter un enseignant encadrant à un étudiant · Consulter les stages et leurs statistiques |
| **Enseignant encadrant** | `ROLE_ENSEIGNANT` | SSR (Thymeleaf) | Consulter les étudiants affectés · Gérer les réunions de suivi · Ajouter des observations et des recommandations · Valider les étapes de progression du stage |
| **Étudiant stagiaire** | `ROLE_ETUDIANT` | CSR (JavaScript + API REST) | Consulter les informations de son stage (étapes, réunions, observations) · Déclarer l'avancement de ses travaux · Déposer les informations ou liens vers ses livrables · Consulter les observations de son encadrant |

### Hors périmètre (v1.0.0)
- Hébergement binaire de fichiers lourds (les livrables sont enregistrés via leurs métadonnées et leur lien URL).
- Envoi automatique de notifications par e-mail ou SMS.
- Authentification externe SSO (LDAP / OAuth2).

---

## 3. Exigences fonctionnelles (User Stories)

### 3.1 Authentification et accès (Transversal)

| ID | User Story | Interface | Tickets |
|---|---|---|---|
| **US-AUTH-01** | **En tant qu'** utilisateur (administrateur, enseignant ou étudiant), **je veux** m'authentifier avec mon e-mail et mon mot de passe **afin d'** accéder de manière sécurisée à l'espace correspondant à mon rôle. | SSR (`/login`) | #15, #17 |
| **US-AUTH-02** | **En tant qu'** utilisateur connecté, **je veux** me déconnecter à tout moment **afin de** fermer ma session en toute sécurité. | SSR & CSR | #15, #17 |
| **US-AUTH-03** | **En tant qu'** utilisateur connecté, **je veux** disposer d'une navigation adaptée à mon rôle **afin de** n'accéder qu'aux fonctionnalités qui me sont autorisées. | SSR & CSR | #15, #17 |

### 3.2 Administrateur pédagogique (SSR)

| ID | User Story | Précisions / Règles métier | Tickets |
|---|---|---|---|
| **US-ADM-01** | **En tant qu'** administrateur pédagogique, **je veux** créer, consulter, modifier et supprimer des étudiants **afin de** maintenir à jour la liste des stagiaires. | Unicité de l'e-mail et du matricule ; renseignement du niveau et de la filière ; suppression contrôlée si un stage est rattaché. | #14, #18 |
| **US-ADM-02** | **En tant qu'** administrateur pédagogique, **je veux** créer, consulter, modifier et supprimer des enseignants **afin de** gérer la liste des encadrants disponibles. | Unicité de l'e-mail ; renseignement du département / spécialité. | #14, #19 |
| **US-ADM-03** | **En tant qu'** administrateur pédagogique, **je veux** créer, consulter, modifier et supprimer des entreprises d'accueil **afin de** gérer le répertoire des partenaires. | Nom, secteur, adresse et coordonnées de contact validés. | #14, #19 |
| **US-ADM-04** | **En tant qu'** administrateur pédagogique, **je veux** créer et modifier un stage (étudiant, entreprise, sujet, période) **afin d'** enregistrer officiellement le stage d'un étudiant. | Vérification `dateFin > dateDebut` ; gestion du `StatutStage`. | #21, #23 |
| **US-ADM-05** | **En tant qu'** administrateur pédagogique, **je veux** affecter (ou réaffecter) un enseignant encadrant à un étudiant en stage **afin d'** assurer son suivi pédagogique. | L'étudiant apparaît immédiatement dans l'espace de l'enseignant affecté. | #21, #23 |
| **US-ADM-06** | **En tant qu'** administrateur pédagogique, **je veux** consulter et rechercher les stages (par statut, étudiant, enseignant ou entreprise) **afin de** suivre l'ensemble des stages de l'établissement. | Vue liste filtrable + accès à la fiche détaillée d'un stage. | #35 |
| **US-ADM-07** | **En tant qu'** administrateur pédagogique, **je veux** consulter un tableau de bord statistique des stages **afin d'** analyser la répartition et l'état d'avancement global. | Total des stages, répartition par `StatutStage`, stages sans encadrant, taux de validation des étapes, charge par enseignant. | #33, #34 |

### 3.3 Enseignant encadrant (SSR)

| ID | User Story | Précisions / Règles métier | Tickets |
|---|---|---|---|
| **US-ENS-01** | **En tant qu'** enseignant encadrant, **je veux** consulter la liste de mes étudiants affectés et leur fiche de stage **afin de** suivre leur progression. | Isolation stricte : un enseignant ne consulte que les stages qui lui sont affectés. | #22, #24 |
| **US-ENS-02** | **En tant qu'** enseignant encadrant, **je veux** planifier, consulter, modifier et clôturer/annuler des réunions de suivi (date, objet, compte rendu, statut) **afin de** tracer les séances d'encadrement. | Cycle de vie géré via `StatutReunion` (`DEMANDEE`, `PLANIFIEE`, `TENUE`, `ANNULEE`, `REFUSEE`) et `OrigineReunion` (`ENSEIGNANT`, `ETUDIANT`), avec détection de chevauchement d'agenda. | #22, #25 |
| **US-ENS-03** | **En tant qu'** enseignant encadrant, **je veux** ajouter des observations et des recommandations sur un stage **afin de** guider l'étudiant et formaliser mes retours. | Typage par `TypeObservation` (`OBSERVATION`, `RECOMMANDATION`), date et auteur enregistrés. | #22, #26 |
| **US-ENS-04** | **En tant qu'** enseignant encadrant, **je veux** valider (ou demander une révision sur) les étapes de progression d'un stage **afin de** certifier l'avancement pédagogique du stagiaire. | Transition contrôlée de `StatutEtape` (`A_FAIRE`, `DECLAREE`, `VALIDEE`, `REJETEE`) et horodatage de validation. | #22, #26 |
| **US-ENS-05** ✚ | **En tant qu'** enseignant encadrant, **je veux** traiter les demandes de réunion de mes étudiants (accepter en fixant un créneau ou refuser avec motif) **afin de** répondre rapidement aux besoins de suivi. | Passage de `DEMANDEE` vers `PLANIFIEE` ou `REFUSEE` (motif obligatoire en cas de refus). *Amélioration ajoutée par l'équipe.* | #47, #49 |

### 3.4 Étudiant stagiaire (CSR + API REST)

| ID | User Story | Précisions / Règles métier | Tickets |
|---|---|---|---|
| **US-ETU-01** | **En tant qu'** étudiant stagiaire, **je veux** consulter les informations de mon stage (sujet, période, entreprise, encadrant, étapes et réunions de suivi) **afin de** suivre mon calendrier et mes jalons. | Chargement asynchrone via `GET /api/...` ; étudiant identifié uniquement par le `Principal` Spring Security. | #27, #31 |
| **US-ETU-02** | **En tant qu'** étudiant stagiaire, **je veux** déclarer l'avancement de mes travaux sur mes livrables (pourcentage, commentaire, difficultés) et déclarer mes étapes terminées **afin d'** informer mon encadrant de ma progression. | Soumission via `POST /api/etudiant/livrables/{livrableId}/avancements` (`201 Created`, pourcentage croissant `0..100`) et `POST /api/etudiant/etapes/{etapeId}/declaration` (`200 OK`, statut `DECLAREE`) avec mise à jour dynamique du DOM sans rechargement complet. | #29, #30, #32 |
| **US-ETU-03** | **En tant qu'** étudiant stagiaire, **je veux** déposer les informations et le lien URL vers mes livrables **afin de** les mettre à disposition de mon encadrant. | Titre obligatoire (≤ 255 car.), description facultative (≤ 4 000 car.), URL HTTP/HTTPS validée (≤ 2 048 car., `javascript:` refusé) et rattachement facultatif à une étape du stage. *(Aucun champ `type` / enum `TypeLivrable` n'a été retenu dans le modèle v1.0.0.)* | #29, #30, #32 |
| **US-ETU-04** | **En tant qu'** étudiant stagiaire, **je veux** consulter les observations et recommandations de mon encadrant **afin d'** améliorer mon travail en conséquence. | Lecture chronologique en CSR depuis l'API REST. | #27, #31 |
| **US-ETU-05** ✚ | **En tant qu'** étudiant stagiaire, **je veux** demander une réunion à mon encadrant (objet, ordre du jour, créneau souhaité facultatif) **afin d'** obtenir un point de suivi sur mon stage. | `POST /api/etudiant/reunions` (`201 Created`) ; une seule demande `DEMANDEE` autorisée par stage (`409 Conflict` si une demande est déjà en attente). *Amélioration ajoutée par l'équipe.* | #47, #48 |

### 3.5 Matrice de traçabilité (Sujet ↔ User Stories)

| Fonctionnalité du sujet | User Stories |
|---|---|
| Admin : Gérer les étudiants et les enseignants | US-ADM-01, US-ADM-02 |
| Admin : Gérer les entreprises d'accueil | US-ADM-03 |
| Admin : Affecter un enseignant à un étudiant | US-ADM-04, US-ADM-05 |
| Admin : Consulter les stages et leurs statistiques | US-ADM-06, US-ADM-07 |
| Enseignant : Consulter les étudiants affectés | US-ENS-01 |
| Enseignant : Gérer les réunions de suivi | US-ENS-02 |
| Enseignant : Ajouter des observations et des recommandations | US-ENS-03 |
| Enseignant : Valider les étapes de progression du stage | US-ENS-04 |
| Étudiant : Consulter les informations de son stage | US-ETU-01 |
| Étudiant : Déclarer l'avancement de ses travaux | US-ETU-02 |
| Étudiant : Déposer les informations ou liens vers ses livrables | US-ETU-03 |
| Étudiant : Consulter les observations de son encadrant | US-ETU-04 |
| ✚ Amélioration équipe : Demander une réunion avec son encadrant / la traiter | US-ETU-05, US-ENS-05 (#47, #48, #49) |

---

## 4. Exigences non fonctionnelles (ENF)

| Catégorie | ID | Exigence | Critère mesurable / Vérification |
|---|---|---|---|
| **Sécurité par rôle** | **ENF-SEC-01** | Authentification obligatoire sur 100 % des routes métier (`/admin/**`, `/enseignant/**`, `/etudiant/**`, `/api/**`). | Redirection vers `/login` pour toute requête SSR non authentifiée ; réponse HTTP `401 Unauthorized` en JSON pour `/api/**`. |
| **Sécurité par rôle** | **ENF-SEC-02** | Contrôle d'accès strict par rôle (`ROLE_ADMIN`, `ROLE_ENSEIGNANT`, `ROLE_ETUDIANT`) et prévention des accès horizontaux (IDOR). | Réponse HTTP `403 Forbidden` en cas de rôle non autorisé ; identité toujours extraite du `Principal` Spring Security, jamais d'un ID transmis par le client. |
| **Sécurité** | **ENF-SEC-03** | Stockage sécurisé des mots de passe et protection web (CSRF, XSS, injection SQL). | Hachage `BCryptPasswordEncoder` (coût ≥ 10) ; jeton CSRF actif sur formulaires SSR (`_csrf`) et API REST (`XSRF-TOKEN` / `X-XSRF-TOKEN`) ; échappement Thymeleaf (`th:text`) et DOM (`textContent`) ; requêtes paramétrées Spring Data JPA uniquement. |
| **Validation** | **ENF-VAL-01** | Validation côté serveur de 100 % des entrées (formulaires SSR et payloads JSON REST). | Bean Validation (`@Valid`, `@NotBlank`, `@Email`, `@Size`, `@Min`/`@Max`, `@URL`/`@Pattern`) sur les DTO `form/` et `request/` + règles métier dans les services (`dateFin > dateDebut`, unicité). |
| **Gestion des erreurs** | **ENF-ERR-01** | Gestion centralisée et différenciée des erreurs SSR et REST, sans exposition de *stacktrace* technique. | `GlobalExceptionHandler` (`@ControllerAdvice`) renvoie les pages `error/403`, `error/404`, `error/500` ; `ApiExceptionHandler` (`@RestControllerAdvice`) renvoie un `ProblemDetail` RFC 9457 (`application/problem+json` : `type`, `title`, `status`, `detail`, `instance`, `timestamp`, et `errors` pour validation/doublon) avec codes HTTP standards (`400`, `401`, `403`, `404`, `409`, `500`). |
| **Portabilité Docker** | **ENF-OPS-01** | Déploiement portable et reproductible du front étudiant (Nginx), de l'application Spring Boot et de la base MySQL. | Lancement complet en une commande `docker compose up --build` ; `Dockerfile` multi-stage (Maven JDK 21 → JRE 21 Alpine) ; démarrage opérationnel < 60 s avec *healthcheck* MySQL et volume persistant. |
| **Configuration** | **ENF-OPS-02** | Séparation des configurations par environnement via les profils Spring. | Profils `dev` (MySQL local ou conteneur Docker via variables d'environnement), `test` (H2 en mémoire `MODE=MySQL`) et `demo` (jeu de données initialisé par `DonneesDemo`), aucun secret en dur dans le code. |
| **Ergonomie** | **ENF-ERG-01** | Interface claire, cohérente et responsive en SSR (Bootstrap 5) comme en CSR (étudiant). | Lisibilité sans défilement horizontal de 768 px à 1920 px ; pattern **Post/Redirect/Get** avec messages flash en SSR ; indicateurs de chargement et retours visuels immédiats (succès / erreur de champ) en CSR. |
| **Performance** | **ENF-PERF-01** | Temps de réponse fluide sur les écrans CRUD, les statistiques et les appels REST. | Temps de réponse serveur < 500 ms sur les opérations courantes en environnement Docker local. |
| **Qualité & Architecture** | **ENF-QUAL-01** | Respect strict du patron MVC en couches, documentation API et intégration continue. | 0 appel `Repository` depuis un contrôleur ; 0 entité JPA exposée directement en vue ou en JSON ; documentation OpenAPI/Swagger (`/swagger-ui.html`) ; CI GitHub Actions verte (`mvn test` : `@DataJpaTest`, JUnit 5/Mockito, MockMvc SSR & REST) avant toute fusion sur `develop`. |

---

## 5. Contraintes techniques

- **Patron architectural :** MVC hybride (Spring MVC SSR + API REST CSR) sur un socle commun de services et repositories (`tn.iit.stages`).
- **Stack :** Java 21, Spring Boot 3, Spring MVC, Spring Data JPA (héritage `JOINED` pour `Utilisateur`), Spring Security, Bean Validation, Thymeleaf + Bootstrap 5, JavaScript (`Fetch API`), MySQL 8, H2 (tests), `springdoc-openapi`, JUnit 5 / Mockito / MockMvc, Docker & Docker Compose, GitHub Actions.
- **Organisation Git :** Branches `main` (versions stables par sprint), `develop` (intégration) et `feature/<n°>-<description>` fusionnées par Pull Request relue par un pair.

---

## 6. Glossaire métier

| Terme | Définition | Correspondance technique |
|---|---|---|
| **Stage** | Période de formation pratique réalisée par un étudiant dans une entreprise d'accueil, caractérisée par un sujet, des dates de début et de fin, un statut global et un enseignant encadrant. | Entité `Stage`, enum `StatutStage` |
| **Étape** | Jalon pédagogique découpant le déroulement d'un stage (ex. analyse, réalisation, tests, soutenance), déclaré par l'étudiant puis validé ou rejeté par l'enseignant encadrant. | Entité `EtapeStage`, enum `StatutEtape` (`A_FAIRE`, `DECLAREE`, `VALIDEE`, `REJETEE`) |
| **Réunion** | Séance de suivi entre l'enseignant encadrant et l'étudiant stagiaire (initiée par l'enseignant ou demandée par l'étudiant), associée à une date, un objet, un compte rendu éventuel, un motif de refus éventuel et un statut. | Entité `Reunion`, enums `StatutReunion` (`DEMANDEE`, `PLANIFIEE`, `TENUE`, `ANNULEE`, `REFUSEE`) et `OrigineReunion` (`ENSEIGNANT`, `ETUDIANT`) |
| **Observation** | Retour pédagogique rédigé par l'enseignant encadrant sur le stage d'un étudiant, qualifié soit comme constat (*observation*), soit comme conseil d'amélioration (*recommandation*). | Entité `Observation`, enum `TypeObservation` (`OBSERVATION`, `RECOMMANDATION`) |
| **Avancement** | Déclaration périodique saisie par l'étudiant stagiaire sur un livrable donné pour indiquer les travaux accomplis, le pourcentage de progression croissant (0 à 100) et les difficultés éventuelles. | Entité `Avancement` (rattachée à `Livrable`) |
| **Livrable** | Production attendue au cours ou à l'issue du stage (ex. rapport intermédiaire, rapport final, dépôt de code, support de présentation), référencée par un titre, une description facultative, une date de dépôt, une URL HTTP/HTTPS et éventuellement une étape associée. *(Pas d'enum `TypeLivrable` dans le modèle v1.0.0 : la nature du livrable est portée par le titre et la description.)* | Entité `Livrable` |
| **Utilisateur** | Compte générique d'authentification (nom, prénom, e-mail, mot de passe chiffré, rôle) spécialisé en `Administrateur`, `Enseignant` ou `Etudiant`. | Entité abstraite `Utilisateur` (`JOINED`), enum `Role` |
| **Entreprise d'accueil** | Organisme partenaire accueillant un ou plusieurs étudiants en stage. | Entité `Entreprise` |
| **SSR (Server-Side Rendering)** | Rendu des pages HTML côté serveur via Thymeleaf avant envoi au navigateur (espaces Administrateur et Enseignant). | `controller/web/`, `templates/` |
| **CSR (Client-Side Rendering)** | Rendu dynamique côté navigateur en JavaScript à partir des données JSON exposées par l'API REST (espace Étudiant). | `controller/api/`, `front/static/etudiant/` |