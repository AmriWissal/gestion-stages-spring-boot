# Partie 6 — Tests et déploiement

*Ticket #40 — rédaction : Wissal Amri. Version à relire par l'équipe. Résultats mesurés le 23/12/2026.*

## 6.1 Stratégie de tests

| Niveau | Outils | Ce qui est vérifié |
|---|---|---|
| Unitaire | JUnit 5, Mockito | Règles des services, sans base ni serveur |
| Persistance | `@DataJpaTest`, H2 | Requêtes, contraintes d'unicité, cascades |
| Contrôleurs | `@WebMvcTest`, MockMvc | Pages, formulaires, redirections, droits |
| Intégration | `@SpringBootTest`, H2 | Parcours complets, de la page à la base |

L'heure vient d'une horloge injectée (`Clock`). Les tests la fixent au 1er mars 2027 : ils donnent le même résultat quel que soit le jour où ils sont lancés.

### Règles métier testées

| Règle | Cas accepté | Cas refusé |
|---|---|---|
| Un seul stage actif par étudiant | Création avec quatre étapes | Étudiant déjà en stage |
| Fin du stage après son début | Dates correctes | Dates égales ou inversées |
| Charge maximale de l'encadrant | Affectation, le stage démarre | Encadrant complet |
| Étapes validées dans l'ordre | Dernière étape, le stage se termine | Étape précédente non validée, étape non déclarée |
| Encadrant du stage seulement | Encadrant affecté | Autre enseignant, sur chaque opération |
| Agenda de l'encadrant | Réunions qui se suivent | Réunions qui se chevauchent |
| Compte rendu après la réunion | Réunion passée | Réunion à venir |
| Une seule demande en attente | Première demande | Deuxième demande |
| Pourcentage croissant de 0 à 100 | 30 % puis 60 % | -1, 101 ou retour en arrière |
| Lien web valide | `https://…` | `javascript:`, `ftp:`, texte simple |

## 6.2 Résultats

Commande : `./mvnw verify`

| Mesure | Résultat |
|---|---|
| Tests | 153 réussis sur 153 |
| Couverture des services (lignes) | 95,1 % |
| Couverture des services (branches) | 84,4 % |
| Couverture de toute l'application (lignes) | 83,9 % |

JaCoCo produit le rapport `target/site/jacoco/index.html`. Le build échoue si moins de 70 % des lignes des services sont couvertes.

> À ajouter à l'assemblage : capture du rapport JaCoCo et capture de la CI (ticket #10).

### Vérifications sur une vraie base

H2 ne se comporte pas exactement comme MySQL. Nous avons donc aussi lancé l'application sur MariaDB 10.4 :

- 10 créations simultanées d'un stage pour le même étudiant : un seul stage créé ;
- 8 planifications simultanées sur le même créneau : une seule réunion créée ;
- redémarrage : aucune donnée de démonstration en double.

## 6.3 Configuration Docker

Le `Dockerfile` a deux étapes :

1. **compilation** avec Maven et le JDK 21 ;
2. **exécution** avec un JRE 21 léger, sans Maven ni code source, et avec un compte non root.

`front/Dockerfile` crée une image Nginx avec les fichiers de l'espace étudiant.

`docker-compose.yml` décrit trois services :

| Élément | Rôle |
|---|---|
| `db` | MySQL 8.4, sans port ouvert vers l'extérieur |
| `app` | Application Spring Boot, construite depuis le code, sans port ouvert vers l'extérieur |
| `front` | Nginx : sert `/etudiant/`, transmet le reste à `app` ; seul service accessible, sur le port 8080 |
| `healthcheck` | Vérifie que chaque service répond vraiment |
| `depends_on` | L'application attend la base, puis le front attend l'application |
| `donnees-mysql` | Volume qui conserve les données |
| `interne` | Réseau privé entre les trois services |

Les mots de passe se règlent dans un fichier `.env`, jamais envoyé sur GitHub. `.env.example` sert de modèle.

## 6.4 Procédure d'installation

Prérequis : Git et Docker Desktop démarré.

```bash
git clone https://github.com/AmriWissal/gestion-stages-spring-boot.git
cd gestion-stages-spring-boot
docker compose up --build
```

L'application est disponible sur `http://localhost:8080`. Les comptes de démonstration sont dans le [README](../../README.md#lancer-le-projet).

| Besoin | Commande |
|---|---|
| Arrêter en gardant les données | `docker compose down` |
| Repartir de zéro (**efface les données**) | `docker compose down -v` |
| Lire les journaux | `docker compose logs -f app` |
| Changer de port | `APP_PORT=8081` dans `.env` |
