# Checklist de recette finale — Gestion des stages

Grille de vérification manuelle de bout en bout avant la fusion `develop` → `main` et le tag `v1.0.0` (ticket **#43**).
Tous les statuts sont initialement **À tester** : à cocher uniquement après exécution réelle.

## Installation Docker propre

| ID | Espace | Scénario | Résultat attendu | Statut | Commentaire |
|---|---|---|---|---|---|
| D-01 | Docker | Réinitialisation `docker compose down -v` puis `docker compose up --build -d` | Les trois conteneurs (`db`, `app`, `front`) démarrent sans erreur, dans cet ordre ; chacun attend que le précédent soit `healthy` | [ ] À tester | |
| D-02 | Docker | Lecture des journaux `docker compose logs -f app` | Message `Started StagesApplication`, aucune erreur SQL/Hibernate fatale | [ ] À tester | |
| D-03 | Docker | Redémarrage `docker compose restart app` | Données de démonstration conservées et non dupliquées (un seul `admin@iit.tn`) | [ ] À tester | |

## Authentification et sécurité

| ID | Espace | Scénario | Résultat attendu | Statut | Commentaire |
|---|---|---|---|---|---|
| S-01 | Sécurité | Accès anonyme à `/admin`, `/enseignant`, `/etudiant/index.html` | Redirection HTTP `302` vers `/login` (avec Docker, `/etudiant/index.html` s'ouvre sans donnée, reçoit `401` de l'API puis renvoie vers `/login?expired`) | [ ] À tester | |
| S-02 | Sécurité | Accès anonyme à `GET /api/etudiant/stage` | HTTP `401`, `Content-Type: application/problem+json`, JSON `ProblemDetail` (`status: 401`) | [ ] À tester | |
| S-03 | Sécurité | Connexion `ETUDIANT` puis accès à `/admin` et `/enseignant` | HTTP `403`, page `templates/error/403.html` sans *stack trace* | [ ] À tester | |
| S-04 | Sécurité | Connexion `ADMIN` ou `ENSEIGNANT` puis accès à `/api/etudiant/profil` | HTTP `403`, JSON `ProblemDetail` (`status: 403`) | [ ] À tester | |
| S-05 | Sécurité | Requête `POST /api/etudiant/livrables` sans en-tête `X-XSRF-TOKEN` | HTTP `403`, JSON `ProblemDetail` (protection CSRF active) | [ ] À tester | |
| S-06 | Sécurité | Accès à une URL inexistante (ex. `/page-inconnue`) | HTTP `404`, page `templates/error/404.html` sans trace technique | [ ] À tester | |
| S-07 | Sécurité | Connexion avec mauvais mot de passe puis déconnexion (`POST /logout`) | Échec → `/login?error` ; déconnexion → `/login?logout`, `JSESSIONID` supprimé | [ ] À tester | |

## Espace Administrateur (SSR)

| ID | Espace | Scénario | Résultat attendu | Statut | Commentaire |
|---|---|---|---|---|---|
| A-01 | Admin | Connexion avec `admin@iit.tn` | Redirection vers `/admin` avec menu complet | [ ] À tester | |
| A-02 | Admin | CRUD sur `/admin/etudiants`, `/admin/enseignants`, `/admin/entreprises` | Création, modification et suppression contrôlée opérationnelles (PRG + message flash) | [ ] À tester | |
| A-03 | Admin | Soumission d'un formulaire invalide (e-mail invalide, champ vide) | Réaffichage du formulaire avec erreurs `BindingResult` par champ | [ ] À tester | |
| A-04 | Admin | Création d'un stage (`dateFin <= dateDebut` puis dates valides) et affectation d'un encadrant | Dates invalides refusées ; stage créé avec 4 étapes ; affectation passe le stage à `EN_COURS` | [ ] À tester | |
| A-05 | Admin | Recherche/filtrage sur `/admin/stages` et consultation `/admin/statistiques` | Filtres statut/entreprise/encadrant fonctionnels ; compteurs cohérents avec les données | [ ] À tester | |

## Espace Enseignant (SSR)

| ID | Espace | Scénario | Résultat attendu | Statut | Commentaire |
|---|---|---|---|---|---|
| E-01 | Enseignant | Connexion avec `sami.karray@iit.tn` | Redirection vers `/enseignant` ; seuls ses propres stages apparaissent | [ ] À tester | |
| E-02 | Enseignant | Tentative d'accès direct au stage d'un collègue (`nadia.jaziri@iit.tn`) | Accès refusé (`403` ou `404`, aucune donnée exposée) | [ ] À tester | |
| E-03 | Enseignant | Planification, modification, annulation et compte rendu de réunion | Conflit de créneau bloqué ; compte rendu enregistré uniquement sur réunion passée | [ ] À tester | |
| E-04 | Enseignant | Ajout d'une observation/recommandation et validation d'une étape déclarée | Retour visible côté étudiant ; étape passe à `VALIDEE` (toutes validées → stage `TERMINE`) | [ ] À tester | |
| E-05 | Enseignant | Traitement des demandes de réunion (refus avec motif puis acceptation) | Refus sans motif bloqué ; refus avec motif passe à `REFUSEE` ; acceptation passe à `PLANIFIEE` | [ ] À tester | |

## Espace Étudiant (CSR)

| ID | Espace | Scénario | Résultat attendu | Statut | Commentaire |
|---|---|---|---|---|---|
| C-01 | Étudiant | Connexion avec `ines.haddad@iit.tn` | Redirection vers `/etudiant/index.html` ; spinner puis affichage stage, étapes, livrables, réunions, observations | [ ] À tester | |
| C-02 | Étudiant | Connexion avec `amal.rekik@iit.tn` (sans encadrant) | Badge *Non encore affecté* ; formulaire de demande de réunion masqué avec message explicatif | [ ] À tester | |
| C-03 | Étudiant | Connexion avec `mehdi.fourati@iit.tn` (sans stage) | État `404` convivial affiché sans bannières d'erreur dupliquées | [ ] À tester | |
| C-04 | Étudiant | Ajout, modification et suppression (modale) d'un livrable | Requêtes `POST`/`PUT`/`DELETE` sans rechargement de page, toasts de confirmation | [ ] À tester | |
| C-05 | Étudiant | Validation `400` (`titre` vide, URL `javascript:alert(1)`) | Erreurs affichées sous les champs correspondants, saisie conservée | [ ] À tester | |
| C-06 | Étudiant | Déclaration d'avancement (`pourcentage` croissant puis décroissant) | `201 Created` met à jour l'historique sans rechargement ; recul refusé (`400`) | [ ] À tester | |
| C-07 | Étudiant | Demande de réunion (`201`) puis deuxième demande tant qu'en attente | Première demande `En attente` ; seconde demande renvoie **`409 Conflict`** affiché dans le formulaire | [ ] À tester | |
| C-08 | Étudiant | Après refus par l'encadrant (scénario E-05), rechargement des réunions | Badge **Refusée** et encadré rouge affichant le `motifRefus` exact | [ ] À tester | |
| C-09 | Étudiant | Simulation erreur réseau (DevTools Offline) et suppression de `JSESSIONID` | Message réseau + bouton *Réessayer* ; session expirée → redirection `/login?expired` | [ ] À tester | |

## Recette des 12 endpoints REST (`/api/etudiant/**`)

Vérification explicite de chacun des **12 endpoints** implémentés dans `EtudiantRestController` (référence : [`docs/api.md`](api.md)). Sur toute route protégée, un appel anonyme doit retourner **`401`** (`ProblemDetail`), un rôle `ADMIN`/`ENSEIGNANT` **`403`** (`ProblemDetail`), et une requête d'écriture sans en-tête `X-XSRF-TOKEN` **`403`** (`ProblemDetail`).

| ID | Méthode & URL | Scénario (nominal / erreurs / sécurité) | Résultat attendu | Statut | Commentaire |
|---|---|---|---|---|---|
| R-01 | `GET /api/etudiant/profil` | Nominal (`ines.haddad@iit.tn`) + anonyme + `ADMIN` | `200 OK` JSON sans `motDePasse` ; `401` anonyme ; `403` rôle non autorisé | [ ] À tester | |
| R-02 | `GET /api/etudiant/stage` | Nominal (`EN_COURS`), `amal.rekik@iit.tn` (`encadrant: null`), `mehdi.fourati@iit.tn` (sans stage) | `200 OK` synthèse complète ; `encadrant: null` sans erreur ; `404` `ProblemDetail` sans stage | [ ] À tester | |
| R-03 | `GET /api/etudiant/stage/etapes` | Nominal (`ines.haddad@iit.tn`) + sans stage (`mehdi.fourati@iit.tn`) | `200 OK` tableau trié par `ordre` croissant (`[]` si vide) ; `404` sans stage | [ ] À tester | |
| R-04 | `GET /api/etudiant/stage/reunions` | Nominal (incluant `DEMANDEE`/`PLANIFIEE`/`TENUE`/`ANNULEE`/`REFUSEE` + `motifRefus`) + sans stage | `200 OK` tableau chronologique (`[]` si vide) ; `404` sans stage | [ ] À tester | |
| R-05 | `GET /api/etudiant/stage/observations` | Nominal (`ines.haddad@iit.tn`) + sans stage | `200 OK` tableau décroissant (`dateCreation DESC`) ; `404` sans stage | [ ] À tester | |
| R-06 | `GET /api/etudiant/livrables` | Nominal (historique `avancements` inclus) + sans stage | `200 OK` liste des `LivrableDTO` (`[]` si aucun) ; `404` sans stage | [ ] À tester | |
| R-07 | `POST /api/etudiant/livrables` | Valide + CSRF ; `titre` vide / URL `javascript:` ; sans CSRF ; `etapeId` d'un autre stage ; stage non `EN_COURS` | `201 Created` + en-tête `Location` ; `400` `ProblemDetail.errors` ; `403` sans CSRF ; `404` étape absente | [ ] À tester | |
| R-08 | `PUT /api/etudiant/livrables/{id}` | Valide propriétaire + CSRF ; autre étudiant (`omar.trabelsi@iit.tn`) ; ID inconnu ; payload invalide | `200 OK` `LivrableDTO` mis à jour ; `403` autre étudiant / sans CSRF ; `404` inconnu ; `400` invalide | [ ] À tester | |
| R-09 | `DELETE /api/etudiant/livrables/{id}` | Propriétaire + CSRF ; autre étudiant ; ID inconnu ; sans CSRF | `204 No Content` (corps vide) ; `403` autre étudiant / sans CSRF ; `404` inconnu | [ ] À tester | |
| R-10 | `POST /api/etudiant/livrables/{livrableId}/avancements` | `%` croissant + CSRF ; `%` décroissant / `> 100` ; livrable d'un autre étudiant ; ID inconnu ; sans CSRF | `201 Created` + en-tête `Location` ; `400` recul / invalide ; `403` autre étudiant / sans CSRF ; `404` inconnu | [ ] À tester | |
| R-11 | `POST /api/etudiant/etapes/{etapeId}/declaration` | Étape `A_FAIRE` ou `REJETEE` + CSRF (PR #85) ; étape déjà `DECLAREE`/`VALIDEE` ; autre étudiant ; ID inconnu ; sans CSRF | `200 OK` `EtapeDTO` (`statut: DECLAREE`) ; `400` déjà déclarée/validée ou stage non `EN_COURS` ; `403` autre étudiant / sans CSRF ; `404` inconnu | [ ] À tester | |
| R-12 | `POST /api/etudiant/reunions` | Première demande + CSRF ; 2e demande tant qu'en attente ; créneau passé ; stage sans encadrant/non `EN_COURS` ; sans CSRF | `201 Created` + en-tête `Location` ; **`409 Conflict`** si déjà `DEMANDEE` ; `400` invalide ; `403` sans CSRF | [ ] À tester | |

## API, documentation et vérification automatisée

| ID | Espace | Scénario | Résultat attendu | Statut | Commentaire |
|---|---|---|---|---|---|
| Q-01 | OpenAPI | Ouverture de `/swagger-ui.html` et `/v3/api-docs` | HTTP `200`, **12 endpoints** `/api/etudiant/**` listés (dont `POST /api/etudiant/etapes/{etapeId}/declaration`), contrôleurs SSR absents | [ ] À tester | |
| Q-02 | Build / JaCoCo | Exécution de `.\mvnw.cmd -B verify` (ou `./mvnw -B verify`) | Tous les tests verts, rapport JaCoCo généré et seuil ≥ 70 % sur `service.impl` validé | [ ] À tester | |
| Q-03 | Livraison | Captures d'écran dans `docs/screenshots/`, PNG UML exportés (`deploiement.png`, `sequence-csr-avancement.png`) et liens `README.md` | Aucune image manquante ni lien cassé | [ ] À tester | |
| Q-04 | CI GitHub | Vérification du workflow `.github/workflows/ci.yml` sur Pull Request vers `develop` | Jobs `build-and-test` (`./mvnw -B -ntp verify`) et `docker-check` (`docker compose config -q` + `docker build`) verts | [ ] À tester | |
