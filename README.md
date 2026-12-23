# Gestion des stages et du suivi des étudiants

Mini-projet **Architectures logicielles évoluées : Framework Spring** — IIT, A.U. 2026/2027.

Application Spring Boot qui permet à un établissement de gérer les étudiants en stage, les entreprises d'accueil, les enseignants encadrants et les étapes du suivi des stages.

**Accès rapide :** [Cahier des charges](docs/cahier-des-charges.md) · [Backlog (Issues)](https://github.com/AmriWissal/gestion-stages-spring-boot/issues) · [Tableau des sprints](https://github.com/users/AmriWissal/projects/1) · [Milestones](https://github.com/AmriWissal/gestion-stages-spring-boot/milestones) · [Pull Requests](https://github.com/AmriWissal/gestion-stages-spring-boot/pulls) · [Règles de collaboration](DEVELOP.md)

---

## Sommaire

1. [Fonctionnalités](#fonctionnalités)
2. [Architecture MVC](#architecture-mvc)
3. [Organisation du code](#organisation-du-code)
4. [Équipe et rôles](#équipe-et-rôles)
5. [Sprints](#sprints)
6. [Backlog](#backlog)
7. [Méthode de travail](#méthode-de-travail)
8. [Documentation et livrables](#documentation-et-livrables)
9. [Lancer le projet](#lancer-le-projet)

---

## Fonctionnalités

| Acteur | Ce qu'il peut faire | Interface |
|---|---|---|
| **Administrateur pédagogique** | Gérer les étudiants, les enseignants et les entreprises d'accueil · Affecter un enseignant encadrant à un étudiant · Consulter les stages et leurs statistiques | SSR (Thymeleaf) |
| **Enseignant encadrant** | Consulter ses étudiants affectés · Gérer les réunions de suivi · Ajouter des observations et des recommandations · Valider les étapes de progression | SSR (Thymeleaf) |
| **Étudiant stagiaire** | Consulter son stage · Déclarer l'avancement de ses travaux · Déposer les liens vers ses livrables · Lire les observations de son encadrant · **Demander une réunion avec son encadrant** ✚ | CSR (JavaScript + API REST) |

✚ **Amélioration proposée par l'équipe**, en plus du sujet : l'étudiant demande une réunion, l'encadrant l'accepte (en fixant la date) ou la refuse avec un motif. Elle est suivie par les tickets #47, #48 et #49 (label `amelioration`).

---

## Architecture MVC

L'application suit le patron **Modèle – Vue – Contrôleur** de Spring MVC, avec **deux vues** (SSR et CSR) qui partagent **le même modèle**.

```
        VUE                         CONTRÔLEUR                         MODÈLE
┌──────────────────────┐   POST   ┌─────────────────────────┐
│ Pages Thymeleaf      │ ───────► │ @Controller             │──┐
│ (admin, enseignant)  │ ◄─────── │ renvoie Model + vue     │  │   ┌──────────┐   ┌──────────────┐   ┌───────┐
└──────────────────────┘   HTML   └─────────────────────────┘  ├─► │ Services │──►│ Repositories │──►│ MySQL │
┌──────────────────────┐   fetch  ┌─────────────────────────┐  │   │ (métier) │   │ (Spring Data)│   └───────┘
│ Front JavaScript     │ ───────► │ @RestController         │──┘   └──────────┘   └──────────────┘
│ (étudiant)           │ ◄─────── │ renvoie un DTO en JSON  │            ▲ entités JPA, DTO, mappers
└──────────────────────┘   JSON   └─────────────────────────┘
```

| Couche | Contenu | Responsable |
|---|---|---|
| **Modèle** | Entités JPA, repositories Spring Data, services (règles métier, `@Transactional`), DTO et mappers | Wissal |
| **Contrôleur** | `@Controller` (renvoie un nom de vue) · `@RestController` (renvoie du JSON) · gestion globale des erreurs | Ali (SSR) · Yessine (REST) |
| **Vue** | Templates Thymeleaf et fragments · front JavaScript de l'étudiant | Ali (SSR) · Yessine (CSR) |

**Règles de l'architecture**

- Un contrôleur n'appelle jamais un repository : il passe toujours par un service.
- Les vues et l'API ne reçoivent que des DTO, jamais d'entité JPA.
- Les règles métier sont dans les services ou les entités, jamais dans un contrôleur ni dans le JavaScript.
- Après un POST réussi en SSR : `redirect:` (Post/Redirect/Get).
- L'utilisateur connecté vient du `Principal` (Spring Security), jamais d'un paramètre envoyé par le client.

**Stack :** Java 21 · Spring Boot 3 · Spring MVC · Spring Data JPA · Spring Security · Bean Validation · Thymeleaf · MySQL · H2 (tests) · springdoc-openapi · JUnit 5 / Mockito · Docker / Docker Compose · GitHub Actions.

---

## Organisation du code

```
src/main/java/tn/iit/stages/
├── model/entity/        Utilisateur (JOINED) → Administrateur, Enseignant, Etudiant ;
│                        Entreprise, Stage, EtapeStage, Reunion, Observation, Avancement, Livrable
├── model/enums/         Role, StatutStage, StatutEtape, StatutReunion, OrigineReunion, TypeObservation
├── repository/          interfaces JpaRepository
├── service/ + impl/     EtudiantService, StageService, SuiviService, AvancementService, LivrableService, StatistiqueService…
├── dto/                 form/ (SSR) · request/ (JSON entrant) · response/ (DTO sortants)
├── mapper/              entité ↔ DTO
├── controller/web/      admin/ et enseignant/ — @Controller ; adapter/ relie les pages aux services
├── controller/api/      EtudiantRestController — @RestController
├── exception/           exceptions métier + GlobalExceptionHandler + ApiExceptionHandler
├── security/            SecurityConfig, UtilisateurDetailsService
└── config/              données de démo, OpenAPI

src/main/resources/
├── templates/           layout/, admin/, enseignant/, error/, login.html
├── static/etudiant/     front CSR (index.html, api.js, app.js)
└── application.yml
```

---

## Équipe et rôles

| Membre | GitHub | Rôle (sujet) | Périmètre | Tickets |
|---|---|---|---|---|
| **Wissal Amri** | [@AmriWissal](https://github.com/AmriWissal) | Étudiant 3 — métier, persistance et intégration | Entités JPA, repositories, services, Docker, tests de persistance | [16 tickets](https://github.com/AmriWissal/gestion-stages-spring-boot/issues?q=is%3Aissue+assignee%3AAmriWissal) |
| **Ali Feki** | [@Ali-Feki-iit](https://github.com/Ali-Feki-iit) | Étudiant 1 — SSR et interface web | Pages Thymeleaf, contrôleurs MVC, formulaires, navigation | [16 tickets](https://github.com/AmriWissal/gestion-stages-spring-boot/issues?q=is%3Aissue+assignee%3AAli-Feki-iit) |
| **Yessine Ben Ameur** | [@Weldiameur](https://github.com/Weldiameur) | Étudiant 2 — API REST et CSR | Contrôleurs REST, DTO, sécurité, gestion des erreurs, front CSR, CI | [15 tickets](https://github.com/AmriWissal/gestion-stages-spring-boot/issues?q=is%3Aissue+assignee%3AWeldiameur) |

---

## Sprints

Chaque sprint est une [milestone GitHub](https://github.com/AmriWissal/gestion-stages-spring-boot/milestones) et a son propre onglet dans le [tableau des sprints](https://github.com/users/AmriWissal/projects/1) (colonnes Todo → In Progress → Done).

| Sprint | Objectif | Échéance | Tickets |
|---|---|---|---|
| [Sprint 0](https://github.com/AmriWissal/gestion-stages-spring-boot/milestone/1) | Cadrage, conception UML, initialisation du projet et CI | 04/12/2026 | 10 |
| [Sprint 1](https://github.com/AmriWissal/gestion-stages-spring-boot/milestone/2) | Socle technique : entités, services CRUD, sécurité, erreurs, CRUD administrateur | 18/12/2026 | 10 |
| [Sprint 2](https://github.com/AmriWissal/gestion-stages-spring-boot/milestone/3) | Stages, affectation des encadrants, espace enseignant | 08/01/2027 | 8 |
| [Sprint 3](https://github.com/AmriWissal/gestion-stages-spring-boot/milestone/4) | Espace étudiant (CSR), statistiques et demande de réunion | 22/01/2027 | 10 |
| [Sprint 4](https://github.com/AmriWissal/gestion-stages-spring-boot/milestone/5) | Tests, Docker, rapport, vidéo et livraison `v1.0.0` | 05/02/2027 | 9 |

**État au 30/11/2026 :** 47 tickets ouverts, 0 terminé. #1 (cahier des charges) et #2 (cas d'utilisation, PR #45) sont en revue. L'état à jour est dans le [tableau des sprints](https://github.com/users/AmriWissal/projects/1).

---

## Backlog

Chaque ticket contient un contexte, une liste de tâches, des critères d'acceptation et ses dépendances (« Bloqué par »). Le préfixe `S<sprint>-<n°>` du titre donne le sprint.

<details open>
<summary><strong>Sprint 0 — Cadrage et conception</strong> (10 tickets)</summary>

| # | Ticket | Responsable |
|---|---|---|
| #1 | Cahier des charges : acteurs, exigences fonctionnelles et non fonctionnelles | Yessine |
| #2 | Diagramme de cas d'utilisation | Ali |
| #3 | Diagramme de classes du domaine (à valider en équipe) | Wissal |
| #4 | Schéma de persistance (modèle relationnel, héritage JOINED) | Wissal |
| #5 | Séquence SSR (l'enseignant valide une étape) + classes de la couche présentation | Ali |
| #6 | Séquence CSR (l'étudiant déclare son avancement) + contrat d'API REST | Yessine |
| #7 | Diagrammes de paquetages et de composants | Ali |
| #8 | Diagramme de déploiement (Docker Compose) | Yessine |
| #9 | Initialiser le projet Spring Boot et la structure en couches | Wissal |
| #10 | CI GitHub Actions : build et tests sur chaque Pull Request | Yessine |

</details>

<details>
<summary><strong>Sprint 1 — Socle technique et CRUD administrateur</strong> (10 tickets)</summary>

| # | Ticket | Responsable |
|---|---|---|
| #11 | Entités Utilisateur (héritage JOINED), Administrateur, Enseignant, Etudiant, Entreprise + repositories | Wissal |
| #12 | Entités Stage, EtapeStage, Reunion, Observation, Avancement, Livrable + repositories | Wissal |
| #13 | Configuration de la base (profils dev/test) et données de démonstration | Wissal |
| #14 | Services CRUD Étudiant, Enseignant, Entreprise + DTO, mappers et validation | Wissal |
| #15 | Spring Security : authentification et autorisations par rôle | Yessine |
| #16 | Gestion globale des erreurs (SSR et REST) | Yessine |
| #17 | Layout Thymeleaf : fragments, Bootstrap, navigation par rôle, page de connexion | Ali |
| #18 | Administrateur : CRUD des étudiants | Ali |
| #19 | Administrateur : CRUD des enseignants et des entreprises | Ali |
| #20 | Socle de l'API REST : conventions, DTO et documentation OpenAPI | Yessine |

</details>

<details>
<summary><strong>Sprint 2 — Stages, affectation, espace enseignant</strong> (8 tickets)</summary>

| # | Ticket | Responsable |
|---|---|---|
| #21 | StageService : création des stages, affectation de l'encadrant, règles métier | Wissal |
| #22 | SuiviService : réunions, observations et validation des étapes | Wissal |
| #23 | Administrateur : gestion des stages et affectation d'un encadrant | Ali |
| #24 | Enseignant : liste des étudiants affectés et fiche de stage | Ali |
| #25 | Enseignant : gestion des réunions de suivi | Ali |
| #26 | Enseignant : observations, recommandations et validation des étapes | Ali |
| #27 | Endpoints étudiant en lecture : stage, étapes, réunions, observations | Yessine |
| #28 | Tests de persistance des repositories (@DataJpaTest) | Wissal |

</details>

<details>
<summary><strong>Sprint 3 — Espace étudiant (CSR) et statistiques</strong> (10 tickets)</summary>

| # | Ticket | Responsable |
|---|---|---|
| #29 | AvancementService et LivrableService | Wissal |
| #30 | Endpoints étudiant en écriture : avancements et livrables | Yessine |
| #31 | Front étudiant : consulter le stage, les étapes, les réunions et les observations | Yessine |
| #32 | Front étudiant : déclarer l'avancement et déposer des livrables | Yessine |
| #33 | StatistiqueService : indicateurs des stages | Wissal |
| #34 | Administrateur : tableau de bord des statistiques | Ali |
| #35 | Administrateur : consultation et recherche des stages | Ali |
| #47 | ✚ Demande de réunion par l'étudiant : modèle et SuiviService | Wissal |
| #48 | ✚ Étudiant : demander une réunion à son encadrant (endpoint + formulaire) | Yessine |
| #49 | ✚ Enseignant : traiter les demandes de réunion (accepter / refuser) | Ali |

</details>

<details>
<summary><strong>Sprint 4 — Tests, Docker, rapport et vidéo</strong> (9 tickets)</summary>

| # | Ticket | Responsable |
|---|---|---|
| #36 | Dockerfile multi-stage et docker-compose (application + MySQL) | Wissal |
| #37 | Tests unitaires des services (JUnit 5 + Mockito) | Wissal |
| #38 | Tests des contrôleurs REST (MockMvc) | Yessine |
| #39 | Tests des contrôleurs SSR (MockMvc) | Ali |
| #40 | Rapport — parties 2 et 6 : architecture logicielle, tests et déploiement | Wissal |
| #41 | Rapport — partie 3 : conception UML (chaque diagramme commenté) | Ali |
| #42 | Rapport — parties 1, 4 et 5 : cahier des charges, réalisation technique, collaboration | Yessine |
| #43 | README, procédure d'installation et recette finale | Yessine |
| #44 | Script et enregistrement de la vidéo de présentation | Ali |

</details>

**Chemin critique :** #9 et #1 → #3 (diagramme de classes) → #11 → #14 → #21 → #22 → #29 → #36. Le ticket #3 bloque presque tous les autres : il doit être validé par les trois membres en premier.

**Labels :** un label par membre (`membre:wissal`, `membre:ali`, `membre:yessine`), un par type de travail (`conception`, `uml`, `infra`, `persistance`, `metier`, `securite`, `ssr`, `api`, `csr`, `feature`, `test`, `docker`, `documentation`, `rapport`, `livraison`), `priorite:haute` pour les tickets qui en bloquent d'autres et `amelioration` pour les fonctionnalités ajoutées par l'équipe.

---

## Méthode de travail

```
feature/<n°>-… ─┐
feature/<n°>-… ─┼──► develop ──(fin de sprint, version testée)──► main  (tag v0.N, puis v1.0.0)
feature/<n°>-… ─┘
```

- `main` : branche principale, versions stables uniquement (une fusion par fin de sprint, `v1.0.0` à la livraison).
- `develop` : branche d'intégration du travail des trois membres, branche par défaut du dépôt.
- `feature/<n°>-…` : une branche par ticket, créée depuis `develop`, fusionnée dans `develop` par Pull Request relue par un autre membre. La PR contient `Closes #<n°>` pour fermer le ticket.

Les détails (commits, Pull Requests, fusion vers `main`, définition de « terminé ») sont dans [DEVELOP.md](DEVELOP.md).

---

## Documentation et livrables

| Livrable | Où | Ticket |
|---|---|---|
| Cahier des charges | [docs/cahier-des-charges.md](docs/cahier-des-charges.md) | #1 |
| Diagrammes UML (sources draw.io `.drawio` + export PNG, commentés) | `docs/uml/` | #2 à #8 |
| Contrat de l'API REST | `docs/api.md` + Swagger UI (`/swagger-ui.html`) | #6, #20 |
| Rapport (15 à 20 pages, 6 parties) | parties 2 et 6 dans `docs/rapport/`, puis dépôt sur la plateforme du cours | #40, #41, #42 |
| Vidéo de présentation | dépôt sur la plateforme du cours | #44 |
| Code source | ce dépôt, tag `v1.0.0` sur `main` | #43 |

---

## Lancer le projet

### Avec Docker

Prérequis : Docker Desktop démarré.

```bash
git clone https://github.com/AmriWissal/gestion-stages-spring-boot.git
cd gestion-stages-spring-boot
docker compose up --build
```

`docker compose down` arrête l'application et garde les données. Pour changer un mot de passe ou le port, copier `.env.example` en `.env`.

### Sans Docker

Prérequis : un JDK 21 (`JAVA_HOME`). Maven n'est pas nécessaire. Sous Linux et macOS, remplacer `.\mvnw.cmd` par `./mvnw`.

| Besoin | Commande |
|---|---|
| Base en mémoire, sans installation (données perdues à l'arrêt) | `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=test,demo"` |
| MySQL local, sur le port 3306 | `.\mvnw.cmd spring-boot:run` |
| Tests et couverture | `.\mvnw.cmd verify` |

Le profil `dev` utilise MySQL avec le compte `root` sans mot de passe. Les variables `DB_URL`, `DB_USERNAME` et `DB_PASSWORD` permettent de changer ces valeurs.

### Comptes de démonstration

L'application s'ouvre sur `http://localhost:8080`. Mot de passe de tous les comptes : `Demo2026!`

| Rôle | Identifiant | À voir |
|---|---|---|
| Administrateur | `admin@iit.tn` | Dossiers, stages, affectations, statistiques |
| Enseignant | `sami.karray@iit.tn` | Trois stages, une étape à valider, une demande de réunion |
| Enseignant | `nadia.jaziri@iit.tn` | Trois stages, dont un annulé |
| Étudiant | `ines.haddad@iit.tn` | Stage complet (interface prévue par les tickets #27 et #31) |

Ces comptes sont fictifs. Ils sont créés une seule fois, avec les profils `dev` et `demo`.
