# S0-04 — Schéma de persistance

![Schéma relationnel](persistance.png)

[Modifier la source Draw.io](persistance.drawio)

Le schéma traduit le [diagramme du domaine](description-classes-domaine.md) en 11 tables. Les noms suivent la convention de Spring Boot : `dateDebut` devient `date_debut`. La base est MySQL 8 en développement et en production, H2 pour les tests.

## Des relations aux clés étrangères

Aucune relation n'est de type plusieurs à plusieurs : il n'y a donc pas de table de jointure.

| Relation du domaine | Clé étrangère | Obligatoire |
|---|---|---|
| Héritage de `Utilisateur` | `administrateur.id`, `enseignant.id`, `etudiant.id` → `utilisateur` | oui |
| Étudiant effectue Stage | `stage.etudiant_id` | oui |
| Entreprise accueille Stage | `stage.entreprise_id` | oui |
| Enseignant encadre Stage | `stage.encadrant_id` | non : le stage peut attendre son encadrant |
| Stage comporte EtapeStage | `etape_stage.stage_id` | oui |
| Stage planifie Reunion | `reunion.stage_id` | oui |
| Stage reçoit Observation | `observation.stage_id` | oui |
| Stage contient Livrable | `livrable.stage_id` | oui |
| Livrable justifie EtapeStage | `livrable.etape_id` | non |
| Livrable historise Avancement | `avancement.livrable_id` | oui (correction du professeur) |
| Reunion donne lieu à Observation | `observation.reunion_id` | non |
| Enseignant rédige Observation | `observation.auteur_id` | oui |

## Pourquoi l'héritage `JOINED` ?

Les attributs communs sont dans `utilisateur`. Chaque rôle a sa table, dont la clé primaire est aussi une clé étrangère vers `utilisateur`.

| Stratégie | Avantage | Inconvénient pour notre projet |
|---|---|---|
| **`JOINED`** (choisie) | `matricule` peut être `NOT NULL`, l'e-mail est unique pour tous les rôles et une clé étrangère peut viser `enseignant` seulement | Une jointure pour charger un utilisateur |
| `SINGLE_TABLE` | Aucune jointure | `matricule` devrait accepter `NULL`, et la base laisserait un étudiant être encadrant |
| `TABLE_PER_CLASS` | Tables indépendantes | L'e-mail serait répété dans trois tables sans unicité globale, et la connexion devrait les interroger toutes |

La jointure coûte peu ici : l'application gère quelques centaines d'utilisateurs, et la recherche à la connexion utilise l'index unique de l'e-mail.

## Contraintes

**Garanties par la base**

- Unicité de `utilisateur.email`, `etudiant.matricule` et `entreprise.email_contact`.
- Unicité de (`stage_id`, `ordre`) : deux étapes d'un stage n'ont pas le même rang.
- `avancement.pourcentage` compris entre 0 et 100.

**Garanties par les services**

- Un seul stage actif par étudiant, date de fin après la date de début, nombre maximum de stages par encadrant (#21).
- Étape et livrable du même stage, pourcentage croissant (#29).
- Champs d'une réunion selon son statut : `date_heure` est vide tant que la demande n'est pas acceptée (#22, #47).

**Suppression.** Supprimer un stage supprime ses étapes, réunions, observations, livrables et avancements, par cascade JPA. En revanche, la base refuse de supprimer un étudiant, un enseignant ou une entreprise lié à un stage.

## Choix de types

- **Statuts et types** en `VARCHAR`, avec le nom de l'énumération. Ajouter un statut ne change pas la table et ne décale pas les valeurs existantes.
- **Textes longs** en `TEXT` (comptes rendus, descriptions, motifs). En `VARCHAR`, ceux de `reunion` pourraient dépasser la taille maximale d'une ligne MySQL (65 535 octets).
- **Tailles** alignées sur les limites des formulaires SSR : 254 pour un e-mail, 255 pour un sujet, 2048 pour un lien.
- **Mot de passe** : seul le hachage BCrypt est enregistré.

## À respecter dans les entités (#11, #12)

- `@Enumerated(EnumType.STRING)` avec `@JdbcTypeCode(SqlTypes.VARCHAR)` : sans cela, Hibernate 6 crée une colonne `ENUM` native sur MySQL.
- `@ManyToOne(fetch = FetchType.LAZY)` sur toutes les clés étrangères.
- `cascade = ALL` et `orphanRemoval = true` seulement de `Stage` vers ses composants et de `Livrable` vers `Avancement`.

## Points liés à la validation du domaine (#3)

Trois décisions en attente peuvent modifier ce schéma : les champs d'une demande de réunion, `niveau` et `filiere`, et l'absence de `TypeLivrable`.
