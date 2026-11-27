# Règles de collaboration

## Branches

```
feature/… ─┐
feature/… ─┼──► develop ──(fin de sprint, version testée)──► main  (tag vX.Y)
feature/… ─┘
```

- `main` : branche principale. Elle ne contient que des versions stables et testées. On n'y pousse jamais directement : elle reçoit uniquement la fusion de `develop` à la fin d'un sprint, puis la fusion finale avant la livraison (tag `v1.0.0`).
- `develop` : branche d'intégration (branche par défaut du dépôt). Elle réunit le travail des trois membres. On n'y pousse jamais directement non plus : tout passe par une Pull Request.
- Une branche par ticket, créée depuis `develop` à jour :
  - `feature/<n°>-<description>` : nouvelle fonctionnalité (ex. `feature/18-crud-etudiants`) ;
  - `fix/<n°>-<description>` : correction ;
  - `docs/<n°>-<description>` : UML, rapport, README ;
  - `chore/<n°>-<description>` : configuration, CI, Docker.

## Commits

Messages courts, au présent, préfixés par le type :

```
feat: ajoute le CRUD des étudiants (#18)
fix: corrige la validation de l'email (#14)
docs: ajoute le diagramme de séquence SSR (#5)
test: ajoute les tests du StageService (#37)
```

## Démarrer un ticket

```bash
git checkout develop
git pull origin develop
git checkout -b feature/18-crud-etudiants
# ... travail, commits ...
git push -u origin feature/18-crud-etudiants
```

## Pull Requests vers `develop`

1. Avant d'ouvrir la PR : `git pull origin develop` dans ta branche et résoudre les conflits éventuels.
2. Ouvrir la PR avec **base : `develop`**, remplir le modèle et écrire `Closes #<n°>`.
3. La CI doit être verte.
4. **Au moins un autre membre relit et approuve** avant la fusion.
5. Fusion en « Squash and merge », puis suppression de la branche.

> Le ticket se ferme automatiquement quand la PR est fusionnée dans `develop` (branche par défaut).

## Fusion de `develop` vers `main` (fin de sprint)

1. Tous les tickets du sprint sont fusionnés dans `develop` et la CI est verte.
2. Test manuel rapide de l'application (et `docker compose up --build` à partir du Sprint 4).
3. Une PR **`develop` → `main`** intitulée « Release Sprint N », approuvée par les **deux autres membres**.
4. Fusion en « Create a merge commit » (pas de squash, pour garder l'historique), puis tag :
   ```bash
   git checkout main && git pull
   git tag -a v0.N -m "Fin du Sprint N"
   git push origin v0.N
   ```
5. La fusion finale avant la livraison crée le tag `v1.0.0`.

## Tableau du backlog

Colonnes : `Todo` → `In Progress` → `In Review` (PR ouverte) → `Done` (PR fusionnée).
Chacun déplace ses propres tickets.

## Définition de « terminé »

- Le code compile et les tests passent (CI verte).
- Les critères d'acceptation du ticket sont tous cochés.
- La PR a été relue et fusionnée dans `develop`.
- La documentation (README, rapport, UML) est mise à jour si besoin.
