# Gestion des stages et du suivi des étudiants

Mini-projet **Architectures logicielles évoluées : Framework Spring** — IIT, A.U. 2026/2027.

Application Spring Boot qui permet à un établissement de gérer les étudiants en stage, les entreprises d'accueil, les enseignants encadrants et les étapes du suivi des stages.

## Architecture

Monolithe modulaire en couches, avec deux interfaces de présentation qui utilisent les mêmes services métier :

- **SSR** : Spring MVC + Thymeleaf (administrateur et enseignant) ;
- **CSR** : front JavaScript qui appelle l'API REST (étudiant).

```
presentation (web SSR, api REST, front CSR)
        │
service (métier, DTO, validation)
        │
repository (Spring Data JPA)  ──►  base de données
```

Stack : Java 21, Spring Boot 3, Spring MVC, Spring Data JPA, Spring Security, Thymeleaf, MySQL, H2 (tests), Docker / Docker Compose, GitHub Actions.

## Équipe et rôles

| Membre | Rôle (sujet) | Périmètre |
|---|---|---|
| **Ali** | Étudiant 1 — SSR et interface web | Pages Thymeleaf, contrôleurs MVC, formulaires, navigation |
| **Yessine** | Étudiant 2 — API REST et CSR | Contrôleurs REST, DTO, sécurité, front CSR, CI |
| **Wissal** | Étudiant 3 — métier, persistance et intégration | Entités JPA, repositories, services, Docker, tests de persistance |

## Sprints

| Sprint | Objectif | Échéance |
|---|---|---|
| Sprint 0 | Cadrage, conception UML, mise en place du dépôt et de la CI | 04/12/2026 |
| Sprint 1 | Socle technique, sécurité et CRUD de l'administrateur | 18/12/2026 |
| Sprint 2 | Stages, affectation des encadrants, espace enseignant | 08/01/2027 |
| Sprint 3 | Espace étudiant (CSR) et statistiques | 22/01/2027 |
| Sprint 4 | Tests, Docker, rapport et vidéo | 05/02/2027 |

Le backlog complet est dans les **Issues** (une milestone par sprint) et dans le tableau **Projects**.

## Règles de travail

- `main` : branche principale, versions stables uniquement (une fusion par fin de sprint, `v1.0.0` à la livraison).
- `develop` : branche d'intégration du travail des trois membres.
- `feature/<n°>-…` : une branche par ticket, créée depuis `develop`, fusionnée dans `develop` par Pull Request relue par un autre membre.

Détails dans [CONTRIBUTING.md](CONTRIBUTING.md).

## Lancer le projet

_À compléter au Sprint 4 (ticket « README et procédure d'installation »)._

```bash
docker compose up --build
```
