# Cas d’utilisation — Gestion des stages et du suivi des étudiants

![Trois acteurs, leurs douze objectifs et le cas commun d’authentification](cas-utilisation.png)

## Commentaire pour le rapport

Le diagramme présente les responsabilités de trois acteurs. L’administrateur pédagogique prépare les dossiers de stage, affecte les encadrants et consulte les statistiques. L’enseignant organise les réunions, formule ses retours et valide les étapes des étudiants qu’il encadre. L’étudiant déclare ses avancées et dépose les informations ou liens vers ses livrables. Une même observation relie ainsi deux parcours : l’encadrant la rédige et l’étudiant concerné la consulte.

La frontière du système délimite les fonctions offertes par l’application. Les associations partent de l’objectif de chaque acteur, indépendamment de la technologie de l’interface. Les opérations de création, consultation, modification et suppression sont regroupées sous « gérer » pour conserver une vue d’ensemble lisible. Chaque cas protégé inclut « S’authentifier », conformément au ticket #2. Une session valide satisfait cette exigence pour les actions suivantes. Le contrôle des droits vérifie ensuite le rôle et le lien avec le stage concerné.

[Source PlantUML](cas-utilisation.puml) · Ticket #2 · Cahier des charges #1
