# Partie 1 — Cahier des charges

*Ticket #42 — rédaction : Yessine Ben Ameur. Version à relire par l'équipe.*

## 1.1 Contexte et problématique

À l'Institut International de Technologie (IIT), le suivi des stages d'ingénieur implique trois acteurs : l'administration pédagogique, les enseignants encadrants et les étudiants stagiaires. Lorsque les échanges reposent sur des e-mails et des tableurs dispersés, l'information se perd rapidement : les affectations deviennent difficiles à suivre, l'historique des réunions n'est pas centralisé, les validations d'étapes manquent de traçabilité et l'administration peine à obtenir une vue synthétique des stages en cours.

Le projet **Gestion des stages et du suivi des étudiants** répond à ce besoin par une application web unique qui centralise le référentiel, formalise le suivi pédagogique et sécurise l'accès aux données selon le rôle de chaque utilisateur.

## 1.2 Objectifs du projet

Les objectifs retenus dans le [cahier des charges](../cahier-des-charges.md) sont les suivants :

- centraliser les étudiants, les enseignants encadrants, les entreprises d'accueil et les stages ;
- tracer l'ensemble du suivi pédagogique : étapes de progression, réunions, observations et recommandations, déclarations d'avancement et liens vers les livrables ;
- mettre en œuvre une architecture MVC hybride (**SSR Thymeleaf** pour l'administration et les enseignants, **CSR JavaScript + API REST** pour les étudiants) au-dessus d'un modèle métier unique ;
- appliquer les pratiques attendues en ingénierie logicielle : contrôle d'accès par rôle (RBAC), validation des entrées, gestion normalisée des erreurs, tests automatisés et déploiement conteneurisé via Docker Compose.

## 1.3 Acteurs et périmètre

| Acteur | Rôle Spring Security | Interface | Responsabilités principales |
|---|---|---|---|
| **Administrateur pédagogique** | `ROLE_ADMIN` | SSR (Thymeleaf) | Gérer les étudiants, enseignants et entreprises · créer et modifier les stages · affecter un encadrant · consulter les stages et statistiques |
| **Enseignant encadrant** | `ROLE_ENSEIGNANT` | SSR (Thymeleaf) | Consulter uniquement ses stagiaires · planifier et clôturer les réunions · rédiger observations et recommandations · valider ou rejeter les étapes · traiter les demandes de réunion |
| **Étudiant stagiaire** | `ROLE_ETUDIANT` | CSR (JS + REST) | Consulter son profil, son stage, ses étapes, réunions et observations · déposer/modifier/supprimer ses livrables · déclarer son avancement · demander une réunion |

**Hors périmètre de la v1.0.0 :** hébergement binaire de fichiers (les livrables sont enregistrés sous forme de liens `http`/`https`), notifications automatiques par e-mail ou SMS, et authentification externe SSO (LDAP / OAuth2).

## 1.4 Exigences fonctionnelles

### Authentification et accès (transversal)

- **US-AUTH-01 / US-AUTH-02** : connexion par e-mail et mot de passe via `/login`, déconnexion sécurisée via `POST /logout` (#15, #17).
- **US-AUTH-03** : navigation et droits d'accès strictement adaptés au rôle de l'utilisateur connecté (#15, #17).

### Administrateur pédagogique (SSR)

- **US-ADM-01 / US-ADM-02 / US-ADM-03** : CRUD des étudiants (e-mail et matricule uniques), des enseignants et des entreprises d'accueil (#14, #18, #19).
- **US-ADM-04 / US-ADM-05** : création/modification des stages (`dateFin > dateDebut`, un seul stage actif par étudiant) et affectation ou réaffectation d'un encadrant en respectant sa charge maximale (#21, #23).
- **US-ADM-06 / US-ADM-07** : recherche et filtrage des stages, tableau de bord statistique (répartition par statut, stages sans encadrant, taux de validation, charge par enseignant) (#33, #34, #35).

### Enseignant encadrant (SSR)

- **US-ENS-01** : consultation des seuls stages affectés à l'enseignant connecté (#22, #24).
- **US-ENS-02** : planification, modification, annulation et compte rendu des réunions (`PLANIFIEE`, `TENUE`, `ANNULEE`), avec détection de chevauchement d'agenda (#22, #25).
- **US-ENS-03 / US-ENS-04** : ajout d'observations ou recommandations (`OBSERVATION`, `RECOMMANDATION`), validation séquentielle ou rejet motivé des étapes (#22, #26).

### Étudiant stagiaire (CSR + API REST)

- **US-ETU-01 / US-ETU-04** : consultation asynchrone du profil, du stage (entreprise et encadrant éventuel), des étapes, des réunions et des observations via `GET /api/etudiant/**` (#20, #27, #31).
- **US-ETU-02 / US-ETU-03** : dépôt, modification et suppression de livrables (URL `http://` ou `https://`), et déclaration d'avancement non décroissant (0 à 100 %) rattachée à chaque livrable (#29, #30, #32).

### Exigence ajoutée par l'équipe (hors sujet initial) : Demander une réunion avec son encadrant

En complément du cahier des charges initial, l'équipe a ajouté une fonctionnalité de **demande de réunion à l'initiative de l'étudiant**, découpée en trois tickets (#47, #48 et #49, label `amelioration`) :

- **Socle métier (#47)** : ajout des statuts `DEMANDEE` et `REFUSEE` dans `StatutReunion`, de l'origine (`ETUDIANT` / `ENSEIGNANT`), des champs `dateDemande`, `creneauSouhaite` et `motifRefus`, et de la règle d'unicité d'une seule demande en attente par stage (`Regle.DEMANDE_DEJA_EN_ATTENTE`).
- **Côté étudiant (#48)** : soumission via `POST /api/etudiant/reunions` et formulaire CSR (objet obligatoire, créneau souhaité futur facultatif, ordre du jour facultatif). Une seconde demande alors qu'une première est toujours `DEMANDEE` renvoie une erreur HTTP **`409 Conflict`**. L'étudiant voit également les demandes refusées avec le motif saisi par l'enseignant.
- **Côté enseignant (#49)** : liste des demandes en attente dans l'espace encadrant, permettant soit d'accepter (en fixant la date, l'heure et le lieu ou le lien de visioconférence), soit de refuser avec un motif obligatoire.

## 1.5 Exigences non fonctionnelles mesurables

| Catégorie | ID | Exigence et critère vérifiable |
|---|---|---|
| Authentification | **ENF-SEC-01** | Accès authentifié obligatoire sur `/admin/**`, `/enseignant/**`, `/etudiant/**` et `/api/etudiant/**` (`302` vers `/login` en SSR, `401` JSON `ProblemDetail` sur `/api/**`) |
| Autorisations / Anti-IDOR | **ENF-SEC-02** | Contrôle strict par rôle (`403` si non autorisé) et identité issue uniquement du `Principal` Spring Security (aucun identifiant client accepté) |
| Sécurité web | **ENF-SEC-03** | Mots de passe hachés avec `BCryptPasswordEncoder` (coût ≥ 10), protection CSRF active (SSR et CSR), rendu échappé (`th:text` côté Thymeleaf, `textContent` côté JS), requêtes JPA paramétrées |
| Validation | **ENF-VAL-01** | Double validation (côté serveur via Jakarta Bean Validation `@Valid` et côté client) avec règles métier vérifiées dans les services |
| Gestion des erreurs | **ENF-ERR-01** | Pages `error/403`, `error/404`, `error/500` en SSR et format RFC 9457 `ProblemDetail` (`application/problem+json`) en REST, sans fuite de *stack trace* |
| Portabilité | **ENF-OPS-01** | Lancement via `docker compose up --build`, `Dockerfile` multi-stage (JDK 21 → JRE 21 Alpine non root), volume persistant et `healthcheck` MySQL |
| Configuration | **ENF-OPS-02** | Profils Spring séparés (`dev` MySQL, `test` H2 en mémoire), aucun secret en dur |
| Ergonomie | **ENF-ERG-01** | Interface responsive (768 px à 1920 px), pattern *Post/Redirect/Get* en SSR, états de chargement, toasts et erreurs par champ sans rechargement en CSR |
| Performance | **ENF-PERF-01** | Réponse fluide sur les opérations courantes (< 500 ms visé en environnement Docker local) — *[À COMPLÉTER : mesure manuelle locale si souhaitée]* |
| Qualité | **ENF-QUAL-01** | Couverture des services ≥ 70 % vérifiée par JaCoCo, documentation OpenAPI (`/swagger-ui.html`) et tests automatisés (`./mvnw -B verify`) |

## 1.6 Traçabilité synthétique

| Exigence | Acteur | Tickets | Routes / Vues principales |
|---|---|---|---|
| US-AUTH-01 à 03 | Tous | #15, #17 | `/login`, `POST /logout`, redirection par rôle `/` |
| US-ADM-01 à 03 | Admin | #14, #18, #19 | `/admin/etudiants`, `/admin/enseignants`, `/admin/entreprises` |
| US-ADM-04 à 07 | Admin | #21, #23, #33, #34, #35 | `/admin/stages`, `/admin/statistiques` |
| US-ENS-01 à 04 | Enseignant | #22, #24, #25, #26 | `/enseignant/stages`, `/enseignant/reunions` |
| US-ETU-01, US-ETU-04 | Étudiant | #20, #27, #31 | `GET /api/etudiant/profil`, `/stage`, `/stage/etapes`, `/stage/reunions`, `/stage/observations` · `/etudiant/index.html` |
| US-ETU-02, US-ETU-03 | Étudiant | #29, #30, #32 | `GET/POST/PUT/DELETE /api/etudiant/livrables`, `POST /api/etudiant/livrables/{livrableId}/avancements` |
| Amélioration réunion | Étudiant & Enseignant | #47, #48, #49 | `POST /api/etudiant/reunions` (`409` si doublon) · `/enseignant/reunions` |
| Erreurs & documentation | Transverse | #16, #20, #38 | `ApiExceptionHandler`, `GlobalExceptionHandler`, `/swagger-ui.html`, `/v3/api-docs` |

> **[Figure 1 — À insérer : `docs/rapport/images/cas-utilisation.png`]** — *Diagramme de cas d'utilisation (source existante : [`docs/uml/cas-utilisation.png`](../uml/cas-utilisation.png)) présentant les trois acteurs et l'extension de demande de réunion.*
