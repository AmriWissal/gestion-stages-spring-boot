# Partie 3 — Conception UML

> Ticket #41 — rédaction : Ali Feki. Version à relire par l'équipe.

Les diagrammes de cette partie sont réalisés au format draw.io, à partir du code de la branche `develop`. Pour rester lisibles, les autres diagrammes que le diagramme de classes global ne montrent que les attributs, les méthodes et les dépendances les plus utiles. Chaque diagramme est suivi d'un commentaire qui explique ce qu'il représente et pourquoi cette conception a été retenue.

Les images et leurs sources modifiables (`.drawio`) sont dans [`docs/rapport/images/`](images/).

## 3.1 Diagramme de paquetages

![Diagramme de paquetages](images/04-paquetages.png)

*Figure 3.1 — Diagramme de paquetages ([source draw.io](images/04-paquetages.drawio))*

**Ce qu'il représente.** Les principales dépendances entre les paquetages de `tn.iit.stages`. Elles vont de la présentation vers le métier, puis vers la persistance. Aucun service ne dépend d'un contrôleur, et aucun contrôleur n'utilise un repository.

**Pourquoi ce choix.** Nous pouvons changer une couche sans toucher aux autres. L'adaptateur réalise les interfaces de `controller.web` et appelle les services : c'est lui qui isole les pages du métier.

## 3.2 Diagramme de classes global

![Diagramme de classes global](images/03-classes-global.png)

*Figure 3.2 — Diagramme de classes global ([source draw.io](images/03-classes-global.drawio))*

**Ce qu'il représente.** Les 11 classes du domaine, avec leurs attributs et leurs méthodes principales, et les 6 énumérations. `Stage` est au centre, car il relie un étudiant, une entreprise et un encadrant.

**Pourquoi ce choix.**

- **Héritage.** `Utilisateur` contient les champs communs aux trois rôles. Avec la stratégie JOINED, chaque rôle a sa propre table et l'e-mail reste unique pour tous.
- **Composition.** Les étapes, les réunions, les observations et les livrables n'existent pas sans leur stage. Ils sont enregistrés et supprimés avec lui.
- **Encadrant facultatif.** La multiplicité 0..1 correspond à un stage qui attend son affectation.
- **Méthodes métier.** Un statut change par une méthode comme `valider()` ou `annuler()`, jamais par un setter. Un état interdit est donc refusé partout.

## 3.3 Diagramme de classes : couche persistance

![Diagramme de classes de la couche persistance](images/05-classes-persistance.png)

*Figure 3.3 — Diagramme de classes de la couche persistance ([source draw.io](images/05-classes-persistance.drawio))*

**Ce qu'il représente.** Les repositories et l'entité gérée par chacun. Chaque repository étend `JpaRepository`, qui fournit les opérations courantes.

**Pourquoi ce choix.** Nous n'avons ajouté que les requêtes utiles au métier. Les méthodes `verrouiller` posent un verrou en écriture : deux requêtes simultanées ne peuvent pas créer deux stages actifs pour le même étudiant. `Avancement` n'a pas de repository, car il est toujours enregistré avec son livrable.

## 3.4 Diagramme de classes : couche métier

![Diagramme de classes de la couche métier](images/06-classes-metier.png)

*Figure 3.4 — Diagramme de classes de la couche métier ([source draw.io](images/06-classes-metier.drawio))*

**Ce qu'il représente.** Les services et leurs implémentations. Chaque service est une interface, réalisée par une seule classe.

**Pourquoi ce choix.** Les contrôleurs et les adaptateurs ne dépendent que des interfaces, ce qui facilite les tests. `AccesStage` centralise une règle essentielle : vérifier que le stage appartient bien à la personne connectée. Sans cette classe, le contrôle serait répété dans quatre services et pourrait être oublié. Une règle non respectée lève une `RegleMetierException`, qui porte un code.

## 3.5 Diagramme de classes : présentation SSR

![Diagramme de classes de la présentation SSR](images/07-classes-ssr.png)

*Figure 3.5 — Diagramme de classes de la présentation SSR ([source draw.io](images/07-classes-ssr.drawio))*

**Ce qu'il représente.** Les classes qui préparent les pages Thymeleaf. Le diagramme se lit de gauche à droite : contrôleur, interface de vue, adaptateur, service. Seule la dépendance principale de chaque classe est dessinée.

**Pourquoi ce choix.** Le contrôleur ne connaît qu'une interface de vue. L'adaptateur réalise cette interface, appelle le service et transforme une exception métier en un résultat simple, que la page affiche. Cette séparation a permis de développer les pages avant les services.

## 3.6 Diagramme de classes : présentation REST

![Diagramme de classes de la présentation REST](images/08-classes-rest.png)

*Figure 3.6 — Diagramme de classes de la présentation REST ([source draw.io](images/08-classes-rest.drawio))*

**Ce qu'il représente.** Le contrôleur REST de l'espace étudiant, ses 12 méthodes, les services qu'il appelle et les principaux DTO échangés.

**Pourquoi ce choix.** Un seul contrôleur suffit, car un seul rôle utilise l'API. Les DTO sont des records Java : ils sont non modifiables et ne montrent pas les entités. Chaque méthode reçoit le `Principal` de Spring Security, noté `p` : l'étudiant ne peut pas indiquer l'identifiant d'un autre.

## 3.7 Diagramme de déploiement

![Diagramme de déploiement](images/09-deploiement.png)

*Figure 3.7 — Diagramme de déploiement ([source draw.io](images/09-deploiement.drawio))*

**Ce qu'il représente.** L'endroit où s'exécute chaque partie. Docker Compose lance trois conteneurs, reliés par un réseau privé nommé `interne` : le front (Nginx), l'application (Spring Boot) et la base (MySQL). Seul le front a un port ouvert, le 8080. Il envoie les fichiers de l'espace étudiant et transmet les autres requêtes à l'application.

**Pourquoi ce choix.** Chaque conteneur a un seul rôle et peut être mis à jour sans toucher aux autres. Le navigateur garde une seule adresse : la session et la protection CSRF marchent sans réglage CORS. Les données sont dans un volume : elles restent disponibles si le conteneur est recréé.

## 3.8 Diagramme de séquence SSR : valider une étape

![Séquence SSR : un enseignant valide une étape](images/10-sequence-ssr.png)

*Figure 3.8 — Séquence SSR : un enseignant valide une étape ([source draw.io](images/10-sequence-ssr.drawio))*

**Ce qu'il représente.** La validation d'une étape que l'étudiant a déclarée terminée. Le service verrouille le stage, vérifie que l'enseignant en est l'encadrant et contrôle l'ordre des étapes. Si la dernière étape est validée, le stage se termine.

**Pourquoi ce choix.** Ce scénario traverse toutes les couches du SSR. La réponse 302 est une redirection : le navigateur relit ensuite la fiche, dont Thymeleaf génère le HTML. Actualiser la page ne renvoie donc pas le formulaire (Post/Redirect/Get).

## 3.9 Diagramme de séquence CSR : déclarer un avancement

![Séquence CSR : un étudiant déclare son avancement](images/11-sequence-csr.png)

*Figure 3.9 — Séquence CSR : un étudiant déclare son avancement ([source draw.io](images/11-sequence-csr.drawio))*

**Ce qu'il représente.** L'envoi d'un avancement, du formulaire à la réponse de l'API. JavaScript envoie du JSON avec un jeton CSRF, que Spring Security vérifie avant le contrôleur.

**Pourquoi ce choix.** Ce scénario montre les contrôles faits des deux côtés. Le serveur contrôle tout de nouveau, car le contrôle fait par le navigateur peut être contourné. En cas de succès, la page se met à jour sans se recharger. En cas d'erreur, l'API répond toujours dans le même format, que le formulaire sait afficher.
