# Règles de collaboration

## Branches

- `main` : toujours stable, on n'y pousse jamais directement.
- Une branche par ticket, créée depuis `main` à jour :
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

## Pull Requests

1. `git pull origin main` puis rebase ou merge de `main` dans ta branche avant d'ouvrir la PR.
2. Remplir le modèle de PR et écrire `Closes #<n°>` pour fermer le ticket automatiquement.
3. La CI doit être verte.
4. **Au moins un autre membre relit et approuve** avant la fusion.
5. Fusion en « Squash and merge », puis suppression de la branche.

## Tableau du backlog

Colonnes : `Todo` → `In Progress` → `In Review` (PR ouverte) → `Done` (PR fusionnée).
Chacun déplace ses propres tickets.

## Définition de « terminé »

- Le code compile et les tests passent (CI verte).
- Les critères d'acceptation du ticket sont tous cochés.
- La PR a été relue et fusionnée dans `main`.
- La documentation (README, rapport, UML) est mise à jour si besoin.
