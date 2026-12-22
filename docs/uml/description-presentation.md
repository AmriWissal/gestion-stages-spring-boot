# S0-05 • Présentation et validation d’une étape

Proposition d’Ali Feki pour revue. Les routes, DTO et signatures restent à confronter au modèle #3, au contrat #6 et au service #22. Les deux schémas décrivent la conception cible.

## Séquence SSR

![Validation par l’encadrant](sequence-ssr.png)

L’enseignant clique sur Valider dans la fiche du stage. Spring Security vérifie la session, le rôle et le jeton CSRF avant le contrôleur. Le contrôleur construit ValidationEtapeForm à partir de l’identifiant du chemin. L’identité de l’enseignant provient du principal authentifié. Le navigateur ne choisit jamais l’encadrant agissant.

SuiviService vérifie dans une transaction que l’étape appartient à un stage encadré par cet enseignant avant de vérifier son statut. Cet ordre évite de révéler le statut à un utilisateur non autorisé. Un refus produit une réponse 403. Une étape déjà validée entraîne un message sans écriture. En cas de succès le service enregistre le changement et renvoie les informations nécessaires à la redirection.

Après un succès ou un doublon, le navigateur suit la redirection vers la fiche. Cette séparation POST puis GET évite de répéter la validation lors d’une actualisation. Le service contrôle à nouveau l’accès en lecture. Le contrôleur dépose le DTO dans le modèle et Spring MVC confie le rendu à Thymeleaf. Les réponses d’erreur sont simplifiées dans le dessin. Un identifiant absent doit aussi être couvert par un test 404.

## Classes de présentation

![Contrôleurs et DTO](classes-presentation.png)

Chaque ligne montre une opération représentative. La première dépendance pointe vers le type reçu, la seconde vers le DTO utilisé pour préparer la réponse. Les attributs sont partiels. AdminEnseignantController gère le référentiel des enseignants tandis que EnseignantController représente l’espace de suivi de l’encadrant. Cette séparation distingue deux responsabilités et deux règles d’accès.

Les contrôleurs MVC placent les DTO dans le modèle ou redirigent après une modification. Pour validerEtape, StageDto intervient lors du GET suivant. Le contrôleur REST expose du JSON au client étudiant. Les deux interfaces passent par les services pour appliquer les mêmes règles et ne transmettent aucune entité JPA. Les services sont omis du diagramme de classes pour garder la présentation lisible.

## Vérifications prévues

- Encadrant affecté, étape ouverte → une écriture, redirection et statut actualisé.
- Deuxième soumission → aucune nouvelle écriture et message explicite.
- Autre encadrant → 403 sans modification.
- POST sans jeton CSRF → 403 avant l’appel métier.
