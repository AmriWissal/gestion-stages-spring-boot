# S0-03 — Diagramme du domaine

![Diagramme des classes](classes-domaine.png)

[Modifier la source Draw.io](classes-domaine.drawio)

`Stage` est la classe centrale. Il associe un étudiant à une entreprise et peut attendre l'affectation d'un encadrant. Les étapes servent à la validation pédagogique. Les livrables représentent les productions de l'étudiant.

## Correction du professeur

`Avancement` est relié directement à `Livrable`. La composition entre `EtapeStage` et `Avancement` est supprimée. Un livrable peut toujours justifier une étape, mais déclarer un pourcentage ne valide pas cette étape.

Un livrable garde l'historique de ses déclarations : la dernière donne son pourcentage courant. Par exemple, après 30 % puis 60 % sur le rapport, il est à 60 %.

## Relations et multiplicités

| Relation | Multiplicités | Justification |
|---|---|---|
| `Utilisateur` ← `Administrateur`, `Enseignant`, `Etudiant` | héritage | Connexion et identité communes, attributs propres à chaque rôle. `Utilisateur` est abstraite : tout compte a un rôle précis. |
| `Etudiant` — `Stage` | 1 — 0..* | Un étudiant peut faire plusieurs stages au cours de ses études, mais **un seul actif à la fois**. Cette règle est contrôlée par `StageService` (#21). |
| `Entreprise` — `Stage` | 1 — 0..* | Un stage se déroule dans une seule entreprise. Une entreprise peut être enregistrée avant d'accueillir un stagiaire. |
| `Enseignant` — `Stage` | 0..1 — 0..* | Le stage est créé avant l'affectation : il peut donc être sans encadrant. |
| `Stage` ◆ `EtapeStage` | 1 — 1..* | Un stage est créé avec ses étapes par défaut. Une étape n'existe pas sans son stage. |
| `Stage` ◆ `Reunion` | 1 — 0..* | Une réunion porte toujours sur un stage précis. |
| `Stage` ◆ `Observation` | 1 — 0..* | Une observation concerne un stage et disparaît avec lui. |
| `Stage` ◆ `Livrable` | 1 — 0..* | Les livrables sont déposés au fil du stage. |
| `Livrable` — `EtapeStage` | 0..* — 0..1 | Un livrable peut justifier une étape, sans obligation. |
| `Livrable` — `Avancement` | 1 — 0..* | Chaque déclaration concerne un seul livrable (correction du professeur). |
| `Reunion` — `Observation` | 0..1 — 0..* | Une observation peut naître d'une réunion ou être écrite à tout moment. |
| `Enseignant` — `Observation` | 1 — 0..* | L'auteur est conservé, même si l'encadrant du stage change. |

Le losange ◆ indique une composition : les éléments sont enregistrés et supprimés avec le stage.

## Cycles de vie

| Objet | Transitions |
|---|---|
| `Stage` | `EN_ATTENTE_AFFECTATION` → `EN_COURS` (encadrant affecté) → `TERMINE` (toutes les étapes validées). `ANNULE` possible avant la fin. |
| `EtapeStage` | `A_FAIRE` → `DECLAREE` (étudiant) → `VALIDEE` ou `REJETEE` (encadrant). Une étape rejetée peut être déclarée de nouveau. |
| `Reunion` planifiée par l'enseignant | `PLANIFIEE` → `TENUE` (compte rendu enregistré) ou `ANNULEE` |
| `Reunion` demandée par l'étudiant ✚ | `DEMANDEE` → `PLANIFIEE` (acceptée, avec une date) ou `REFUSEE` (avec un motif) |

✚ Amélioration proposée par l'équipe (#47, #48, #49).

Les signatures du diagramme montrent les paramètres principaux. Le code pourra en ajouter, comme la durée ou le lien de visioconférence d'une réunion.

## Décisions à valider en équipe

Nos documents se contredisent ou sont muets sur ces points. Le diagramme suit la colonne « Proposition ». Approuver la PR vaut accord.

| # | Question | Proposition | Impact |
|---|---|---|---|
| 1 | Qui déclare une étape terminée ? La page de l'enseignant n'affiche « Valider » que sur une étape `DECLAREE`. | L'étudiant, par `EtapeStage.declarer()` | Service #29, endpoint #30, front #32 |
| 2 | Statut d'une réunion passée : `TENUE` ou `REALISEE` ? | `TENUE`, déjà utilisé dans les pages SSR | Cahier des charges (US-ENS-02) |
| 3 | Champs d'une demande de réunion | `origine`, `objet`, `ordreDuJour`, `creneauSouhaite`, `motifRefus` | Ticket #47, qui cite `demandeeParEtudiant` et `motifDemande` |
| 4 | Statuts d'une étape : 3 ou 4 ? | Les 4 du diagramme | Ticket #12, qui en cite 3 |
| 5 | Comment rejeter une étape ? Aucune page ne le permet, alors que US-ENS-04 prévoit une demande de révision. | Ajouter le rejet avec motif | Service #22, page #26 |
| 6 | Quand un stage passe-t-il `EN_COURS` ? | Dès l'affectation de l'encadrant | Service #21 |
| 7 | Calcul de l'avancement global du stage | Étapes validées / total des étapes | Service #21, pages #24 |
| 8 | Nombre maximum de stages actifs par encadrant | 8, réglable dans `application.yml` | Service #21 |
| 9 | `niveau` et `filiere` de l'étudiant, absents du formulaire | Textes facultatifs, à ajouter au formulaire plus tard | Entité #11, page #18 |
| 10 | `TypeLivrable`, cité par le cahier des charges et le README | Ne pas l'ajouter : le titre et la description suffisent | Cahier des charges (US-ETU-03), README |

Après accord, les tickets et documents cités dans la colonne « Impact » seront mis à jour.
