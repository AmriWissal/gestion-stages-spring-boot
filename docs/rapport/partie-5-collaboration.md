# Partie 5 — Collaboration et organisation GitHub

*Ticket #42 — rédaction : Yessine Ben Ameur. Version à relire par l'équipe.*

## 5.1 Méthodologie et organisation sur GitHub

Le développement est découpé en **5 sprints** matérialisés par des milestones GitHub (d'après le backlog du [`README.md`](../../README.md)) :

| Sprint | Objectif principal | Échéance | Tickets |
|---|---|---|---|
| **Sprint 0** | Cadrage, conception UML, initialisation Spring Boot et CI | 04/12/2026 | 10 |
| **Sprint 1** | Entités, profils BDD, services CRUD, sécurité, erreurs, layout SSR et OpenAPI | 18/12/2026 | 10 |
| **Sprint 2** | Stages, affectation, espace enseignant, endpoints REST étudiant en lecture et tests JPA | 08/01/2027 | 8 |
| **Sprint 3** | Espace étudiant CSR, statistiques, recherche stages et amélioration demande de réunion | 22/01/2027 | 10 |
| **Sprint 4** | Tests, Docker, rapport, vidéo et livraison `v1.0.0` | 05/02/2027 | 9 |

Chaque tâche est suivie dans un ticket GitHub structuré (contexte, tâches, critères d'acceptation, dépendances « Bloqué par ») et déplacée sur le tableau Kanban GitHub Projects : **`Todo` → `In Progress` → `In Review` → `Done`**.

La **définition de « terminé »** ([`DEVELOP.md`](../../DEVELOP.md)) impose : compilation et tests verts, critères d'acceptation tous cochés, Pull Request relue et approuvée par un pair avant fusion dans `develop`, et documentation mise à jour si nécessaire.

> **[Figure 6 — À insérer : `docs/rapport/images/github-projects-board.png`]** — *Capture du tableau Kanban GitHub Projects (onglet Sprint 3 ou Sprint 4) montrant les colonnes Todo / In Progress / In Review / Done et les labels par membre et domaine.*

## 5.2 Stratégie de branches et workflow Pull Request

Le dépôt applique un workflow dérivé de GitFlow (défini dans [`DEVELOP.md`](../../DEVELOP.md)) :

| Branche | Rôle | Règle d'intégration |
|---|---|---|
| `main` | Versions stables et testées | Reçoit uniquement une PR `develop` → `main` en fin de sprint (merge commit + tag `v0.N` puis `v1.0.0`) |
| `develop` | Branche d'intégration (par défaut) | Aucun push direct : fusion par **Squash and merge** via PR approuvée par au moins un autre membre |
| `feature/<n°>-<desc>` | Nouvelle fonctionnalité | Créée depuis `develop`, une branche par ticket (ex. `feature/48-demande-reunion-etudiant`) |
| `fix/<n°>-<desc>` | Correction ciblée | Ex. `fix/25-prochaines-reunions`, `fix/3-relation-avancement-livrable` |
| `docs/<n°>-<desc>` | Documentation et UML | Ex. `docs/3-validation-domaine`, `docs/4-schema-persistance` |

**Conventions appliquées :**
- **Commits** courts au présent, préfixés par le type et référençant le ticket (`feat:`, `fix:`, `docs:`, `test:`, `chore:`), ex. `feat: ajoute la demande de réunion étudiant (REST + CSR) (#48)`.
- **Pull Requests** ciblant `develop`, contenant `Closes #<n°>` pour la fermeture automatique du ticket à la fusion.

*[À COMPLÉTER : préciser si des règles de protection de branches GitHub (required reviews, status checks CI) sont activées sur `main` et `develop`.]*

## 5.3 Répartition des responsabilités

D'après [`README.md`](../../README.md) et l'historique Git (`git shortlog -sn --all` — plusieurs alias d'auteur regroupent une même personne) :

| Membre | Périmètre principal | Tickets clés livrés (d'après `git log --merges`) |
|---|---|---|
| **Wissal Amri** (`AmriWissal`) | Modèle JPA, repositories, services métier, Docker, rapport parties 2 & 6 | #9, #11, #12, #13, #14, #21/#22/#29/#47 (regroupés dans #12), #28, #33, #36, #37, #40 |
| **Ali Feki** (`Ali Feki` / `AliFeki004` / `Ali-Feki-iit`) | Contrôleurs SSR, templates Thymeleaf, navigation, statistiques, tests SSR | #2, #5, #7, #17, #18, #19, #23, #24, #25, #26, #34, #35, #39, #49 |
| **Yessine Ben Ameur** (`yassine ben ameur` / `oussema-yassine`) | Sécurité, gestion des erreurs, API REST, OpenAPI, front CSR, tests REST, rapport parties 1, 4 & 5 | #1, #6 (branche distante), #15, #16, #20, #27, #30, #31, #32, #38, #48, #42 (en cours) |

*(Note : les compteurs exacts de commits/PR et commentaires de revue par personne doivent être vérifiés sur GitHub Insights si souhaités dans le rapport final — `[À COMPLÉTER : lien ou capture GitHub Insights / Contributors]`.)*

## 5.4 Suivi des Pull Requests et historique réel

Extrait vérifié des Pull Requests fusionnées dans `develop` (issu de `git log --merges --oneline`) :

| PR | Branche | Objet / Ticket(s) | Statut |
|---|---|---|---|
| #46 / #50 | `docs/readme-backlog` | Documentation README et backlog | Fusionnée |
| #51 | `feature/1-cahier-des-charges` | Cahier des charges (#1) | Fusionnée |
| #52 | `feature/5-sequence-ssr` | Séquence SSR et classes présentation (#5) | Fusionnée |
| #53 | `feature/7-paquetages-composants` | Diagrammes de paquetages et composants (#7) | Fusionnée |
| #57 | `feature/19-crud-enseignants-entreprises` | CRUD enseignants et entreprises (#19) | Fusionnée |
| #58 | `fix/2-integration-cas-utilisation` | Correction intégration cas d'utilisation (#2) | Fusionnée |
| #59 | `feature/23-creation-affectation-stages` | Création et affectation des stages (#23) | Fusionnée |
| #60 | `feature/24-espace-enseignant` | Espace enseignant (#24) | Fusionnée |
| #61 | `feature/25-gestion-reunions` | Gestion des réunions (#25) | Fusionnée |
| #62 | `fix/25-prochaines-reunions` | Correction affichage prochaines réunions (#25) | Fusionnée |
| #63 | `feature/26-observations-validation-etapes` | Observations et validation des étapes (#26) | Fusionnée |
| #64 | `feature/49-demandes-reunion` | Traitement enseignant des demandes de réunion (#49) | Fusionnée |
| #65 | `feature/34-tableau-bord-statistiques` | Tableau de bord statistiques admin (#34) | Fusionnée |
| #66 | `feature/35-consultation-recherche-stages` | Consultation et recherche stages (#35) | Fusionnée |
| #67 | `feature/39-tests-mockmvc` | Tests MockMvc SSR (#39) | Fusionnée |
| #71 | `feature/14-services-crud` | Services CRUD et adaptateurs (#14) | Fusionnée |
| #72 | `feature/11-entites-utilisateurs` | Entités Utilisateur et Entreprise (#11) | Fusionnée |
| #73 | `feature/15-spring-security` | Configuration Spring Security (#15) | Fusionnée |
| #74 | `feature/16-gestion-erreurs` | Gestion globale des erreurs SSR et REST (#16) | Fusionnée |
| #75 | `feature/12-stages-et-suivi` | Entités stages/suivi, services, Docker et tests (#12, #21, #22, #28, #29, #33, #36, #37, #40, #47) | Fusionnée |
| #76 | `feature/20-socle-api-rest` | Socle API REST et OpenAPI (#20) | Fusionnée |
| #77 | `feature/27-rest-etudiant-lecture` | Endpoints REST étudiant en lecture (#27) | Fusionnée |
| #78 | `feature/30-rest-avancements-livrables` | Endpoints REST avancements et livrables (#30) | Fusionnée |
| #79 | `feature/31-csr-etudiant-consultation` | Front CSR consultation étudiant (#31) | Fusionnée |
| #80 | `feature/32-csr-avancements-livrables` | Front CSR livrables et avancements (#32) | Fusionnée |
| #81 | `feature/48-demande-reunion-etudiant` | Demande de réunion étudiant REST + CSR (#48) | Fusionnée |
| #82 | `feature/38-tests-mockmvc-rest` | Couverture complète MockMvc REST (#38) | Fusionnée |

> **[Figure 7 — À insérer : `docs/rapport/images/github-prs-closed.png`]** — *Capture de l'onglet Pull Requests (Closed / Merged) montrant l'enchaînement des PR fusionnées dans `develop`.*

## 5.5 Gestion des conflits et synchronisation d'équipe

Les incidents et alignements ci-dessous sont tous issus de faits réels observés dans le dépôt et l'historique Git :

| Situation rencontrée | Cause | Solution retenue |
|---|---|---|
| **Bean `passwordEncoder` dupliqué sur `develop`** (PR #71 et PR #73) | Deux branches parallèles (`feature/14-services-crud` et `feature/15-spring-security`) ont chacune déclaré un `@Bean PasswordEncoder` (`MotDePasseConfig` et `SecurityConfig`), provoquant `BeanDefinitionOverrideException` au démarrage de `@SpringBootTest` | Suppression du doublon lors de l'intégration sur `develop` (vérifiée ensuite par `StagesApplicationTest` vert dans `./mvnw -B verify`) |
| **Blocage de dépendance sur `#27`** | La branche `feature/27-rest-etudiant-lecture` a été démarrée avant la fusion de `feature/12-stages-et-suivi` (PR #75) contenant les entités et services `StageService`/`SuiviService` | Arrêt volontaire à l'inspection plutôt que d'inventer des entités factices ; reprise de `#27` uniquement après la fusion de la PR #75 dans `develop` |
| **Écart entre le brouillon initial S0-06 et le modèle livré** | Les routes de lecture, la relation `Avancement` → `Livrable` et les noms de champs de `DemandeReunionRequest` (`objet`, `ordreDuJour`, `creneauSouhaite`) ont évolué avec le modèle final (#12/#29/#47) | Alignement de `EtudiantRestController`, du front CSR et de `docs/api.md` sur le modèle réel livré par la couche métier, sans dupliquer d'entités ni de DTO |
| **Validation CSRF hybride sur la déconnexion et les tests MockMvc** | `SpaCsrfTokenRequestHandler` n'accepte le jeton brut du cookie `XSRF-TOKEN` qu'en en-tête `X-XSRF-TOKEN` (et non en champ `_csrf`) ; `csrf()` de `spring-security-test` remplace en mémoire le dépôt cookie par la session | Déconnexion CSR effectuée via `fetch("/logout", { method: "POST" })` avec en-tête `X-XSRF-TOKEN`, et tests dédiés du vrai flux cookie + en-tête sans `.with(csrf())` |
| **Corrections post-revue / post-fusion (`fix/*`)** | Ajustement de la relation UML `Avancement`–`Livrable` (`5925d25`, `#3`), intégration du diagramme de cas d'utilisation (PR #58) et affichage des prochaines réunions (PR #62) | Isolation de chaque correctif dans une branche `fix/<n°>-...` dédiée puis PR vers `develop` |

*[À COMPLÉTER : ajouter, si applicable, un exemple de conflit résolu directement dans l'interface GitHub Web UI lors d'une revue de PR (non visible dans l'historique local).]*

## 5.6 Captures d'écran à intégrer à la partie 5

1. **`docs/rapport/images/github-projects-board.png`** : vue du tableau Kanban GitHub Projects montrant la répartition des tickets et les labels.
2. **`docs/rapport/images/github-prs-closed.png`** : liste des Pull Requests fusionnées dans `develop`.
3. **`docs/rapport/images/github-pr-review-ci.png`** : détail d'une PR représentative (ex. PR #81 ou PR #82) montrant la description `Closes #...`, la revue/approbation d'un pair et le statut CI vert.
4. **`docs/rapport/images/github-network-graph.png`** : graphe réseau GitHub (*Insights → Network*) illustrant la stratégie de branches `feature/*` → `develop` → `main`.
