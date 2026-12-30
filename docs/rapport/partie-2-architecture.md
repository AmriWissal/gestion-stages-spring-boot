# Partie 2 — Architecture logicielle

*Ticket #40 — rédaction : Wissal Amri. Version à relire par l'équipe.*

## 2.1 Style architectural

L'application est un **monolithe en couches**, construit avec Spring Boot 3.5 et Java 21. Elle suit le patron **Modèle – Vue – Contrôleur** et propose deux interfaces au-dessus du même métier :

- un rendu côté serveur (**SSR**) avec Thymeleaf, pour l'administrateur et l'enseignant ;
- un rendu côté client (**CSR**) en JavaScript, qui appelle une API REST, pour l'étudiant.

| Choix étudié | Avantage | Décision |
|---|---|---|
| **Monolithe en couches** | Une seule application à tester et à déployer, une seule transaction par opération | **Retenu** : trois développeurs, un domaine unique, quelques centaines d'utilisateurs |
| Microservices | Déploiement et montée en charge séparés | Écarté : réseau, données réparties et supervision à gérer, sans besoin réel |
| Architecture hexagonale complète | Métier indépendant du framework | Écartée : trop de classes de conversion pour ce projet |

Nous gardons toutefois une idée de l'architecture hexagonale. Les pages SSR dépendent d'interfaces (`StagesVue`, `ReunionsVue`…) définies avec les contrôleurs. Des **adaptateurs** relient ces interfaces aux services. Les pages ont ainsi été écrites et testées avant les services, et chacun a pu avancer en parallèle.

## 2.2 Découpage logique

![Diagramme de paquetages](../uml/paquetages.png)

*Figure — Dépendances entre paquetages. Elles vont toujours vers le métier : un service ne connaît ni les pages ni l'API.*

| Couche | Paquetages | Responsabilité |
|---|---|---|
| Présentation | `controller.web`, `controller.api`, templates | Recevoir la requête, valider le format, choisir la réponse |
| Adaptation | `controller.web.adapter` | Traduire les DTO et les exceptions métier pour les pages |
| Métier | `service`, `service.impl` | Appliquer les règles, vérifier les droits, délimiter les transactions |
| Échange | `dto`, `mapper` | Transporter les données sans exposer les entités |
| Domaine | `model.entity`, `model.enums` | Représenter les objets et protéger leur cycle de vie |
| Persistance | `repository` | Lire et écrire avec Spring Data JPA |
| Transverse | `security`, `config`, `exception` | Authentification, horloge, données de démonstration, erreurs |

Quatre règles guident le code :

1. un contrôleur n'appelle jamais un repository ;
2. une entité JPA ne sort jamais de la couche métier ;
3. l'utilisateur connecté vient de Spring Security, jamais d'un paramètre de la requête ;
4. les changements de statut passent par une méthode de l'entité, par exemple `etape.valider()`, et non par un *setter*.

## 2.3 Un exemple : valider une étape

![Séquence SSR](../uml/sequence-ssr.png)

*Figure — Validation d'une étape par l'enseignant.*

1. `SuiviPedagogiqueController` reçoit le formulaire et lit l'e-mail de l'utilisateur connecté.
2. `SuiviPedagogiqueAdapter` appelle `SuiviService`.
3. `AccesStage` charge le stage, verrouille sa ligne et vérifie que l'enseignant en est l'encadrant.
4. `SuiviServiceImpl` contrôle que les étapes précédentes sont validées, puis appelle `etape.valider()`.
5. Si c'était la dernière étape, le stage passe au statut `TERMINE`.
6. Le contrôleur redirige vers la fiche : recharger la page ne renvoie donc pas le formulaire (*Post/Redirect/Get*).

Si une règle est violée, le service lève une `RegleMetierException` qui porte un code (`Regle`). L'adaptateur le traduit en message pour la page. L'API pourra traduire le même code en réponse JSON, sans dupliquer la règle.

## 2.4 Persistance

![Diagramme de classes du domaine](../uml/classes-domaine.png)

*Figure — Le stage est au centre du domaine. Ses étapes, réunions, observations et livrables sont enregistrés et supprimés avec lui.*

- **Héritage `JOINED`** : `Utilisateur` contient les champs communs, et chaque rôle a sa table. L'e-mail est unique pour tous les rôles, et le matricule peut rester obligatoire.
- **Chargement `LAZY`** sur les relations vers un seul objet. Les listes de stages utilisent un `@EntityGraph` pour tout charger en une requête.
- **`open-in-view: false`** : toutes les données sont lues dans le service. Une page ne déclenche jamais de requête cachée.
- **Contraintes en base** en plus des contrôles du service : e-mail, matricule et rang d'une étape uniques, clés étrangères.

### Accès simultanés

Deux requêtes simultanées pourraient toutes deux constater qu'un étudiant n'a pas de stage, puis en créer un chacune. Le service verrouille donc la ligne concernée (`PESSIMISTIC_WRITE`) avant de contrôler la règle. Le niveau d'isolation `READ_COMMITTED` lui permet de relire ensuite les dernières valeurs.

## 2.5 Sécurité

- Connexion par formulaire et session. Les mots de passe sont hachés avec BCrypt.
- Chaque espace est réservé à un rôle : `/admin`, `/enseignant`, `/etudiant` et `/api/etudiant`.
- Le rôle ne suffit pas : le service vérifie aussi que le stage appartient à l'utilisateur. Un enseignant ne peut pas agir sur le stage d'un collègue en changeant l'identifiant dans l'adresse.
- Les formulaires et les appels JavaScript sont protégés contre les attaques CSRF.
- Seuls les liens `http` et `https` sont acceptés pour les livrables et les visioconférences.

## 2.6 Découpage physique

![Diagramme de composants](../uml/composants.png)

*Figure — Les accès SSR et CSR utilisent les mêmes services.*

| Nœud | Contenu | Communication |
|---|---|---|
| Poste client | Navigateur | HTTP vers le port 8080 |
| Conteneur `front` | Nginx 1.28, HTML et JavaScript de l'espace étudiant | HTTP vers `app`, port 8080 du réseau interne |
| Conteneur `app` | Java 21, Tomcat intégré, application | JDBC vers `db`, port 3306 |
| Conteneur `db` | MySQL 8.4, volume `donnees-mysql` | Réseau interne seulement |

Seul `front` est accessible depuis l'extérieur de Docker. La configuration est détaillée dans la [partie 6](partie-6-tests-deploiement.md).

## 2.7 Limites et évolutions

- Le schéma est créé par Hibernate (`ddl-auto: update`). Une mise en production demanderait un outil de migration comme Flyway.
- Les sessions sont en mémoire : elles sont perdues au redémarrage, et plusieurs instances demanderaient un stockage partagé.
- Les livrables sont des liens. Le dépôt de fichiers est hors du périmètre.
