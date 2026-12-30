# Partie 4 — Réalisation technique

*Ticket #42 — rédaction : Yessine Ben Ameur. Version à relire par l'équipe.*

## 4.1 Choix techniques et environnement

Les versions ci-dessous proviennent directement de `pom.xml`, `Dockerfile` et `docker-compose.yml`.

| Couche | Technologie | Version réelle | Rôle |
|---|---|---|---|
| Langage | Java | 21 | Records, `switch` expressions, exécution principale |
| Framework | Spring Boot (`spring-boot-starter-parent`) | 3.5.16 | Auto-configuration, Tomcat intégré, profils |
| Web SSR | Spring MVC + Thymeleaf + `thymeleaf-extras-springsecurity6` | géré par Boot 3.5.16 | Pages administrateur et enseignant |
| Web REST | Spring MVC (`@RestController`) | géré par Boot 3.5.16 | API JSON de l'espace étudiant |
| Sécurité | Spring Security 6 | géré par Boot 3.5.16 | Authentification session, RBAC, BCrypt, CSRF |
| Persistance | Spring Data JPA / Hibernate | géré par Boot 3.5.16 | Accès aux données, héritage `JOINED`, verrous |
| Validation | Jakarta Bean Validation (`spring-boot-starter-validation`) | géré par Boot 3.5.16 | Contrôle des formulaires et requêtes JSON |
| Documentation API | `springdoc-openapi-starter-webmvc-ui` | 2.8.15 | OpenAPI 3 (`/v3/api-docs`) et Swagger UI (`/swagger-ui.html`) |
| UI CSS/JS | Bootstrap WebJar + CSS3 + JavaScript ES6 natif | Bootstrap 5.3.3 | Layout responsive, modale, toasts, `fetch()` sans build Node |
| Bases de données | MySQL (prod/Docker) · H2 en mémoire (tests) | MySQL 8.4 (`docker-compose.yml`) | Persistance relationnelle et tests isolés |
| Productivité | Lombok | géré par Boot 3.5.16 | Réduction du code répétitif (`@Getter`, `@RequiredArgsConstructor`) |
| Tests & qualité | JUnit 5, Mockito, MockMvc, JaCoCo | JaCoCo 0.8.13 | Tests unitaires, tranches web/JPA, rapport et seuil ≥ 70 % |
| Conteneurisation | Docker & Docker Compose | images `maven:3.9-eclipse-temurin-21` / `eclipse-temurin:21-jre-alpine` | Déploiement multi-stage reproductible |
| CI | GitHub Actions | *[À COMPLÉTER : fichier absent sur cette branche — vérifier `.github/workflows/` sur le dépôt GitHub]* | Exécution automatisée du build et des tests |

## 4.2 Architecture applicative côté API REST et front CSR

L'espace étudiant se trouve dans `front/static/etudiant/`. Avec Docker, il est servi par un conteneur Nginx séparé, sans étape de compilation JavaScript (`npm` non requis) :

- **`index.html`** : coquille HTML5 pure (aucun attribut Thymeleaf `th:*`), chargeant Bootstrap 5.3.3 depuis le WebJar local, `/css/stages.css` et `styles.css`.
- **`api.js`** : client `fetch()` centralisé (`get`, `post`, `put`, `del`, `logout`), transmettant `credentials: "same-origin"`, lisant le cookie `XSRF-TOKEN` pour l'en-tête `X-XSRF-TOKEN`, détectant les expirations de session (`401` ou redirection `/login` → `/login?expired`), gérant `204 No Content` et traduisant les réponses `ProblemDetail` en instances `ApiError`.
- **`forms.js`** : utilitaires réutilisables (`clearFormErrors`, `showFieldError`, `applyApiFormErrors`, `setSubmitting`, `showToast`, `isValidHttpUrl`).
- **`app.js`** : orchestration des appels en deux temps via `Promise.allSettled` (`profil` et `stage`, puis `etapes`, `livrables`, `reunions` et `observations`), mise à jour du DOM sans rechargement et rendu exclusif par `createElement` / `textContent` pour prévenir toute faille XSS.

Chaque requête suit un trajet strict : `front/static/etudiant/api.js` → Nginx → `EtudiantRestController` → interface `@Service` (`EtudiantService`, `StageService`, `LivrableService`, `AvancementService`, `SuiviService`) → `@Repository` → entité JPA → DTO `record` JSON.

> **[Figure 2 — À insérer : `docs/rapport/images/sequence-csr-avancement.png`]** — *Diagramme de séquence CSR (déclaration d'avancement sur un livrable). Non présent dans `docs/uml/` sur cette branche : à ajouter depuis la source de conception #6 si disponible.*

> **[Figure 3 — À insérer : `docs/rapport/images/etudiant-csr-dashboard.png`]** — *Capture d'écran du tableau de bord étudiant (`/etudiant/index.html`) montrant la synthèse du stage, la barre d'avancement, la frise des étapes, les livrables et les réunions.*

## 4.3 Endpoints REST et sécurité de l'API

### Inventaire complet des endpoints implémentés (`EtudiantRestController`)

Tous les endpoints sont préfixés par `/api/etudiant`, réservés à `ROLE_ETUDIANT` et documentés dans [`docs/api.md`](../api.md).

| Méthode | URL | Entrée | Sortie | Codes HTTP | Description |
|---|---|---|---|---|---|
| `GET` | `/api/etudiant/profil` | — | `EtudiantProfilResponse` | `200`, `401`, `403`, `404` | Profil public sans mot de passe |
| `GET` | `/api/etudiant/stage` | — | `StageEtudiantResponse` | `200`, `401`, `403`, `404` | Stage actif (ou plus récent), `entreprise` et `encadrant` nullable |
| `GET` | `/api/etudiant/stage/etapes` | — | `List<EtapeDTO>` | `200`, `401`, `403`, `404` | Étapes ordonnées par `ordre` croissant (`[]` si vide) |
| `GET` | `/api/etudiant/stage/reunions` | — | `List<ReunionDTO>` | `200`, `401`, `403`, `404` | Toutes les réunions (`DEMANDEE`, `PLANIFIEE`, `TENUE`, `ANNULEE`, `REFUSEE` + `motifRefus`) |
| `GET` | `/api/etudiant/stage/observations` | — | `List<ObservationDTO>` | `200`, `401`, `403`, `404` | Observations et recommandations (plus récentes d'abord) |
| `GET` | `/api/etudiant/livrables` | — | `List<LivrableDTO>` | `200`, `401`, `403`, `404` | Livrables et leur historique d'avancement |
| `POST` | `/api/etudiant/livrables` | `LivrableRequest` | `LivrableDTO` + `Location` | `201`, `400`, `401`, `403`, `404` | Dépôt d'un livrable (`http`/`https` uniquement) |
| `PUT` | `/api/etudiant/livrables/{id}` | `LivrableRequest` | `LivrableDTO` | `200`, `400`, `401`, `403`, `404` | Mise à jour d'un livrable de l'étudiant connecté |
| `DELETE` | `/api/etudiant/livrables/{id}` | — | corps vide | `204`, `401`, `403`, `404` | Suppression d'un livrable et de son historique |
| `POST` | `/api/etudiant/livrables/{livrableId}/avancements` | `AvancementRequest` | `AvancementDTO` + `Location` | `201`, `400`, `401`, `403`, `404` | Déclaration d'avancement non décroissant sur un livrable |
| `POST` | `/api/etudiant/reunions` | `DemandeReunionRequest` | `ReunionDTO` + `Location` | `201`, `400`, `401`, `403`, `404`, `409` | Demande de réunion (`409` si demande déjà `DEMANDEE`) |

**Alignements réalisés par rapport au brouillon initial (S0-06) :**
- les routes de consultation ont été regroupées sous `/api/etudiant/stage/...` (`etapes`, `reunions`, `observations`) conformément à `#27` ;
- chaque `Avancement` étant rattaché à un `Livrable` dans le modèle domaine (`#12`/`#29`), la déclaration passe par `POST /api/etudiant/livrables/{livrableId}/avancements` (et l'entité `Livrable` ne porte pas de champ `type`) ;
- `DemandeReunionRequest` (`#48`) expose `objet`, `ordreDuJour` et `creneauSouhaite` afin de correspondre exactement au modèle livré par `#47`.

### Mécanismes de sécurité (`tn.iit.stages.security`)

- **Authentification** : `UtilisateurDetailsService` charge l'entité `Utilisateur` par e-mail normalisé en minuscules, vérifie `isActif()`, mappe `Role` vers `ROLE_<NAME>` et utilise `BCryptPasswordEncoder` (coût par défaut 10).
- **Redirection post-connexion** : `RoleBasedAuthenticationSuccessHandler` redirige `ROLE_ADMIN` vers `/admin`, `ROLE_ENSEIGNANT` vers `/enseignant` et `ROLE_ETUDIANT` vers `/etudiant/index.html`.
- **Autorisations par URL et OpenAPI** : `/login`, `/error/**`, ressources statiques/WebJars, `/swagger-ui.html`, `/swagger-ui/**` et `/v3/api-docs/**` sont publics ; `/admin/**`, `/enseignant/**`, `/etudiant/**` et `/api/etudiant/**` sont restreints à leurs rôles respectifs (`@EnableMethodSecurity` actif).
- **CSRF hybride SSR + CSR** : `CookieCsrfTokenRepository.withHttpOnlyFalse()` combiné à `SpaCsrfTokenRequestHandler` et `CsrfCookieFilter`. Les formulaires Thymeleaf envoient le jeton `_csrf` masqué (XOR), tandis que `fetch()` envoie le jeton brut du cookie `XSRF-TOKEN` dans l'en-tête `X-XSRF-TOKEN` — y compris pour `POST /logout` depuis le front CSR.
- **Prévention IDOR** : toutes les méthodes de `EtudiantRestController` injectent `Principal` et transmettent exclusivement `principal.getName()` aux services. Les opérations sur un livrable vérifient la propriété dans `AccesStage.verrouillerPourEtudiant` (`AccesRefuseException` → `403`).
- **Réponses JSON `401`/`403`** : `RestAuthenticationEntryPoint` et `RestAccessDeniedHandler` distinguent les chemins `/api/**` (réponse `application/problem+json`) des pages SSR (redirection `/login` ou erreur `403`).

```java
@PostMapping(value = "/reunions", consumes = MediaType.APPLICATION_JSON_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE)
public ResponseEntity<ReunionDTO> demanderReunion(
        @Valid @RequestBody DemandeReunionRequest request, Principal principal) {
    ReunionDTO created = suiviService.demanderReunion(request, principal.getName());
    URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}").buildAndExpand(created.id()).toUri();
    return ResponseEntity.created(location).body(created);
}
```

> **[Figure 4 — À insérer : `docs/rapport/images/swagger-ui.png`]** — *Capture de Swagger UI (`/swagger-ui.html`) montrant les 11 endpoints `/api/etudiant/**`, les schémas `ProblemDetail` et la réponse `409` sur `POST /api/etudiant/reunions`.*

## 4.4 Persistance des données

Les entités JPA (`tn.iit.stages.model.entity`) sont au nombre de onze (plus l'utilitaire `Emails`) :

- **Comptes (`JOINED`)** : `Utilisateur` (classe abstraite portant `email` unique en minuscules, `motDePasse`, `role`, `actif`, `dateCreation`) spécialisée en `Administrateur`, `Enseignant` et `Etudiant` (`matricule` unique).
- **Cœur métier** : `Entreprise`, `Stage` (liant `etudiant`, `entreprise`, `encadrant` nullable, avec `@OrderBy` sur ses collections `etapes`, `reunions`, `observations` et `livrables`), `EtapeStage`, `Reunion`, `Observation`, `Livrable` et `Avancement`.
- **Énumérations** : `Role`, `StatutStage`, `StatutEtape`, `StatutReunion` (`DEMANDEE`, `PLANIFIEE`, `TENUE`, `ANNULEE`, `REFUSEE`), `OrigineReunion` (`ENSEIGNANT`, `ETUDIANT`), `TypeObservation`.

Points notables sur les requêtes et profils :
- **Profils Spring** : `application-dev.yml` cible MySQL (`localhost:3306/gestion_stages` par défaut ou variables d'environnement Docker), `application-test.yml` utilise H2 en mémoire (`MODE=MySQL`, `ddl-auto: create-drop`). `open-in-view: false` garantit l'absence de requêtes paresseuses hors transaction.
- **Requêtes métier clés** : `StageRepository.findByEtudiantEmailOrderByDateDebutDescIdDesc` (sélection du stage actif ou du plus récent), `StageRepository.verrouiller` (`PESSIMISTIC_WRITE`), `ReunionRepository.existsByStageIdAndStatut(..., DEMANDEE)` (unicité de la demande en attente), `ReunionRepository.demandesEnAttente` et `ReunionRepository.planifieesEntre` (détection des chevauchements d'agenda).

## 4.5 Validation des données et gestion globale des erreurs

### Double validation

- **Serveur (Jakarta Bean Validation)** : `@Valid` sur chaque `@RequestBody` REST (`AvancementRequest`, `LivrableRequest`, `DemandeReunionRequest`), avec messages en français et contrôle de protocole URL `@Pattern(regexp = "^(?i)https?://\\S+$")` complété par `LienWeb.exigerValide` (rejetant `javascript:` et `ftp:`). Côté SSR, les contrôleurs conservent `BindingResult` pour réafficher les formulaires Thymeleaf.
- **Client (CSR)** : `forms.js` vérifie les mêmes limites avant l'envoi avec `novalidate`, et projette les erreurs serveur `ProblemDetail.errors` directement sous les champs correspondants (`is-invalid` + `.invalid-feedback`) sans effacer la saisie.

### Format normalisé `ProblemDetail` (RFC 9457)

`ProblemDetailFactory` unifie la structure JSON produite par la sécurité (`401`/`403`) et par `ApiExceptionHandler` (`@RestControllerAdvice(basePackages = "tn.iit.stages.controller.api")`) avec `Content-Type: application/problem+json` :

- `MethodArgumentNotValidException` / `ConstraintViolationException` → `400` avec map `errors` (concaténation propre si plusieurs erreurs sur un même champ) ;
- `HttpMessageNotReadableException`, `MethodArgumentTypeMismatchException`, `MissingServletRequestParameterException`, `RegleMetierException` (hors conflits) → `400` ;
- `RessourceIntrouvableException` / `NoResourceFoundException` → `404` ;
- `DoublonException`, `DataIntegrityViolationException`, et règles `DEMANDE_DEJA_EN_ATTENTE`, `DEMANDE_DEJA_TRAITEE`, `CRENEAU_OCCUPE` → `409` ;
- `AccessDeniedException` (incluant `AccesRefuseException`) → `403` ;
- exception inattendue → `500` générique journalisé côté serveur via SLF4J, sans fuite de message SQL ou de *stack trace*.

Exemple réel de réponse `409 Conflict` sur `POST /api/etudiant/reunions` :

```json
{
  "type": "https://gestion-stages.iit.tn/problems/conflict",
  "title": "Conflit",
  "status": 409,
  "detail": "Une demande de réunion est déjà en attente.",
  "instance": "/api/etudiant/reunions",
  "timestamp": "2026-12-23T18:30:00Z"
}
```

Côté SSR, `GlobalExceptionHandler` (`@ControllerAdvice(basePackages = "tn.iit.stages.controller.web")`) renvoie les vues `templates/error/403.html`, `404.html` et `500.html` avec le vrai code HTTP. Dans `application.yml`, `server.error.whitelabel.enabled: false`, `include-stacktrace: never`, `include-message: never`, `include-exception: false` et `include-binding-errors: never` sécurisent aussi les erreurs gérées par `BasicErrorController`.

> **[Figure 5 — À insérer : `docs/rapport/images/csr-erreur-409-validation.png`]** — *Capture du formulaire « Demander une réunion » montrant l'erreur `409 Conflict` (demande déjà en attente) ou les erreurs `400` affichées sous les champs.*

## 4.6 Vérification automatisée (tests REST et couverture)

Suite de tests dédiée à la couche API, sécurité et erreurs (`src/test/java/tn/iit/stages/`) :

- **`controller/api/`** : `EtudiantRestControllerTest` (lecture), `EtudiantWriteRestControllerTest` (écriture et `409`), `EtudiantRestGapCoverageTest` (flux réel cookie `XSRF-TOKEN` + `X-XSRF-TOKEN`, ID non numériques `400`, limites de taille, JSON mal formé, anti-IDOR complet, hygiène `409`/`500`) et `OpenApiDocsTest` (vérification de `/v3/api-docs` et exclusion des vues SSR).
- **`security/`** : `UtilisateurDetailsServiceTest`, `SecurityConfigTest`, `EtudiantStaticPageTest` (accès statique CSR et absence d'attributs Thymeleaf).
- **`exception/`** : `ApiExceptionHandlerTest` et `GlobalExceptionHandlerTest`.

Résultats mesurés localement lors de la dernière exécution complète de **`.\mvnw.cmd -B verify`** (sur `feature/38-tests-mockmvc-rest`, le 23/12/2026 ; voir aussi la [partie 6](partie-6-tests-deploiement.md)) :

| Indicateur | Valeur mesurée |
|---|---|
| Tests exécutés / réussis / échecs | **231 / 231 / 0** (0 ignoré) |
| Couverture `EtudiantRestController` (lignes / instructions / méthodes) | **100 %** (27/27 lignes, 140/140 instructions, 11/11 méthodes) |
| Couverture `tn.iit.stages.security` (lignes / branches) | **97,3 %** (107/110) / **75,0 %** (24/32) |
| Couverture `tn.iit.stages.exception` (lignes / branches) | **79,3 %** (119/150) / **50,0 %** (26/52) |
| Couverture `tn.iit.stages.service.impl` (lignes — seuil ≥ 70 %) | **94,0 %** (331/352) |
| Couverture globale de l'application (lignes / branches) | **83,7 %** (1530/1828) / **61,8 %** (396/641) |

*(Note : la capture du rapport `target/site/jacoco/index.html` et l'exécution de la CI GitHub Actions sont à joindre lors de l'assemblage final.)*
