# S0-03 — Diagramme du domaine

![Diagramme des classes](classes-domaine.png)

[Modifier la source Draw.io](classes-domaine.drawio)

Le stage associe un étudiant à une entreprise et peut attendre l’affectation d’un encadrant. Les étapes servent à la validation pédagogique. Les livrables représentent les productions de l’étudiant.

## Correction demandée

Avancement est relié directement à Livrable. La composition entre EtapeStage et Avancement est supprimée. Un livrable peut toujours justifier une étape. La déclaration d’un pourcentage ne valide pas automatiquement cette étape.

## Proposition à valider avec l’équipe

Chaque avancement concerne un seul livrable. Un livrable accepte zéro à plusieurs déclarations, afin de conserver leur historique. Par exemple, deux déclarations à 30 % et 60 % sur le rapport donnent un état courant de 60 % si la dernière déclaration fait foi. Le calcul global du stage reste à définir.

Les opérations declarerAvancement et getPourcentageCourant sont proposées sur Livrable. EtapeStage conserve valider et rejeter. La proposition de persistance utilise avancement.livrable_id comme clé étrangère obligatoire. Le serveur doit vérifier que le livrable appartient au stage de l’étudiant connecté.

À synchroniser avec le schéma relationnel (#4), la séquence CSR (#6), les entités (#12), les services (#29), les endpoints (#30) et le formulaire étudiant (#32).
