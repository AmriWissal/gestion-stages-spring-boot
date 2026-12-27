# Contrat de l'API REST — Gestion des stages

Documentation de référence pour l'API REST consommée par le front JavaScript (CSR) de l'espace étudiant (`/api/etudiant/**`).

## Documentation interactive (OpenAPI / Swagger UI)

- **Swagger UI** : `/swagger-ui.html`
- **Spécification OpenAPI JSON** : `/v3/api-docs`
- **Périmètre scanné** : package `tn.iit.stages.controller.api` et chemins `/api/**` uniquement (les contrôleurs Thymeleaf SSR ne sont pas exposés).
- **Diagramme de séquence CSR** : [`docs/uml/sequence-csr-avancement.drawio`](uml/sequence-csr-avancement.drawio) *(export PNG `sequence-csr-avancement.png` à générer depuis app.diagrams.net)*.

## Conventions générales

- **Préfixe** : `/api/etudiant`
- **Format de réponse** : JSON (`application/json`)
- **Authentification** : session HTTP Spring Security (`JSESSIONID`), rôle **`ROLE_ETUDIANT`** requis sur `/api/etudiant/**`.
- **Anti-IDOR** : l'identité de l'étudiant provient exclusivement du `Principal` Spring Security. Aucun identifiant (`etudiantId`, `stageId`, `matricule`, `email`) n'est accepté en chemin, paramètre ou en-tête.
- **Protection CSRF** : active sur toutes les routes `/api/**`. Pour toute requête d'écriture (`POST`, `PUT`, `PATCH`, `DELETE`), lire le cookie non-HttpOnly `XSRF-TOKEN` et le transmettre dans l'en-tête HTTP `X-XSRF-TOKEN`.
- **Contrat d'erreur** : RFC 9457 (`ProblemDetail`, `Content-Type: application/problem+json`) avec les champs `type`, `title`, `status`, `detail`, `instance`, `timestamp`, et `errors` (`Map<String, String>`) pour les erreurs de validation ou de doublon.

### Codes HTTP standards

| Code | Signification |
|---|---|
| `200 OK` | Lecture ou mise à jour réussie |
| `400 Bad Request` | Données invalides ou règle métier non respectée |
| `401 Unauthorized` | Utilisateur non authentifié (`ProblemDetail`) |
| `403 Forbidden` | Rôle insuffisant ou jeton CSRF absent/invalide (`ProblemDetail`) |
| `404 Not Found` | Ressource ou stage introuvable (`ProblemDetail`) |
| `409 Conflict` | Doublon ou contrainte d'intégrité (`ProblemDetail`) |
| `500 Internal Server Error` | Erreur interne générique sans détail technique (`ProblemDetail`) |

## Vue d'ensemble des endpoints

| Méthode | URL | Rôle | Description | Ticket |
|---|---|---|---|---|
| `GET` | `/api/etudiant/profil` | `ETUDIANT` | Consulter le profil de l'étudiant connecté | #20 |
| `GET` | `/api/etudiant/stage` | `ETUDIANT` | Consulter la synthèse du stage actif (ou plus récent) | #27 |
| `GET` | `/api/etudiant/stage/etapes` | `ETUDIANT` | Lister les étapes du stage (triées par `ordre` croissant) | #27 |
| `GET` | `/api/etudiant/stage/reunions` | `ETUDIANT` | Lister les réunions et demandes de réunion (ordre chronologique) | #27 |
| `GET` | `/api/etudiant/stage/observations` | `ETUDIANT` | Lister les observations et recommandations (plus récentes d'abord) | #27 |
| `GET` | `/api/etudiant/livrables` | `ETUDIANT` | Lister les livrables et leur historique d'avancement | #30 |
| `POST` | `/api/etudiant/livrables` | `ETUDIANT` | Déposer un livrable (`201 Created`, en-tête `Location`) | #30 |
| `PUT` | `/api/etudiant/livrables/{id}` | `ETUDIANT` | Modifier un livrable de l'étudiant connecté (`200 OK`) | #30 |
| `DELETE` | `/api/etudiant/livrables/{id}` | `ETUDIANT` | Supprimer un livrable de l'étudiant connecté (`204 No Content`) | #30 |
| `POST` | `/api/etudiant/livrables/{livrableId}/avancements` | `ETUDIANT` | Déclarer un avancement sur un livrable (`201 Created`, en-tête `Location`) | #30 |
| `POST` | `/api/etudiant/etapes/{etapeId}/declaration` | `ETUDIANT` | Déclarer une étape terminée, avant la validation de l'encadrant (`200 OK`) | #29 |
| `POST` | `/api/etudiant/reunions` | `ETUDIANT` | Demander une réunion à l'encadrant (`201 Created`, `409` si demande en attente) | #48 |

> **Note de conception** : chaque `Avancement` étant rattaché à un `Livrable` dans le modèle domaine (#12/#29), la déclaration d'avancement est exposée sous `/api/etudiant/livrables/{livrableId}/avancements` et l'historique est inclus directement dans chaque `LivrableDTO` retourné par `GET /api/etudiant/livrables`. La déclaration d'une étape est une action séparée (`AvancementService.declarerEtape`) : déclarer un pourcentage ne déclare pas l'étape.

## Détail des endpoints

### `GET /api/etudiant/profil`

Retourne le profil public de l'étudiant authentifié sans donnée sensible (jamais de `motDePasse` ni d'entité JPA).

- **Méthode service appelée** : `EtudiantService.getProfilByEmail(principal.getName())`
- **DTO de réponse** : `EtudiantProfilResponse`

**Réponse `200 OK` (`application/json`) :**

```json
{
  "id": 12,
  "matricule": "IIT-2026-042",
  "nom": "Ben Ameur",
  "prenom": "Yessine",
  "email": "yessine.benameur@iit.tn",
  "filiere": "Génie Logiciel",
  "niveau": "3GL",
  "telephone": "+216 20 000 000",
  "role": "ETUDIANT"
}
```

**Erreurs possibles (`application/problem+json`) :** `401`, `403`, `404` (`"Étudiant introuvable."`).

---

### `GET /api/etudiant/stage`

Retourne la synthèse du stage actif (`EN_ATTENTE_AFFECTATION` ou `EN_COURS`) de l'étudiant connecté ou, à défaut, de son stage le plus récent (`dateDebut DESC, id DESC`). Ne contient pas de collections imbriquées ni de mot de passe.

- **Méthode service appelée** : `StageService.consulterStagePourEtudiant(principal.getName())`
- **DTO de réponse** : `StageEtudiantResponse`

**Réponse `200 OK` (`application/json`) :**

```json
{
  "id": 1,
  "sujet": "Conception d'un portail de suivi des stages",
  "description": "Application hybride Spring MVC SSR et CSR.",
  "dateDebut": "2027-02-01",
  "dateFin": "2027-06-01",
  "statut": "EN_COURS",
  "tauxAvancement": 50,
  "entreprise": {
    "id": 7,
    "raisonSociale": "Alpha Technologies",
    "secteur": "Développement logiciel",
    "adresse": "Route de Tunis km 10",
    "ville": "Sfax",
    "emailContact": "contact@alpha.tn",
    "tuteurNom": "Karim Trabelsi"
  },
  "encadrant": {
    "id": 9,
    "nom": "Ben Ali",
    "prenom": "Sami",
    "email": "sami.benali@iit.tn",
    "departement": "Informatique",
    "grade": "Maître Assistant"
  }
}
```

*(Tant qu'aucun encadrant n'est affecté, `"encadrant": null`.)*

**Erreurs possibles (`application/problem+json`) :** `401`, `403`, `404` (`"Aucun stage n'est actuellement associé à votre compte."`).

---

### `GET /api/etudiant/stage/etapes`

Retourne la liste des étapes du stage de l'étudiant connecté, ordonnées par `ordre` croissant (`[]` si aucune étape).

- **Méthode service appelée** : `StageService.consulterPourEtudiant(principal.getName()).etapes()`
- **DTO de réponse** : `List<EtapeDTO>`

**Réponse `200 OK` (`application/json`) :**

```json
[
  {
    "id": 10,
    "ordre": 1,
    "libelle": "Cadrage du sujet",
    "description": "Définition des objectifs et du périmètre.",
    "dateEcheance": "2027-03-01",
    "statut": "VALIDEE",
    "dateValidation": "2027-02-28T16:30:00",
    "motifRejet": null
  }
]
```

**Erreurs possibles (`application/problem+json`) :** `401`, `403`, `404`.

---

### `GET /api/etudiant/stage/reunions`

Retourne la liste complète des réunions et demandes de réunion (statuts `DEMANDEE`, `PLANIFIEE`, `TENUE`, `ANNULEE`, `REFUSEE` avec `motifRefus`), triées par `dateHeure, id` croissant (`[]` si aucune réunion).

- **Méthode service appelée** : `StageService.consulterPourEtudiant(principal.getName()).reunions()`
- **DTO de réponse** : `List<ReunionDTO>`

**Réponse `200 OK` (`application/json`) :**

```json
[
  {
    "id": 5,
    "stageId": 1,
    "etudiant": "Yessine Ben Ameur",
    "objet": "Point d'avancement sprint 2",
    "ordreDuJour": "Validation du modèle UML",
    "origine": "ENSEIGNANT",
    "statut": "PLANIFIEE",
    "dateDemande": null,
    "creneauSouhaite": null,
    "dateHeure": "2027-03-15T10:30:00",
    "dureeMinutes": 30,
    "lieu": "Salle B12",
    "lienVisio": null,
    "motifRefus": null,
    "compteRendu": null
  },
  {
    "id": 6,
    "stageId": 1,
    "etudiant": "Yessine Ben Ameur",
    "objet": "Revue rapport",
    "ordreDuJour": "Plan détaillé",
    "origine": "ETUDIANT",
    "statut": "REFUSEE",
    "dateDemande": "2027-03-10T09:00:00",
    "creneauSouhaite": "2027-03-12T14:00:00",
    "dateHeure": null,
    "dureeMinutes": 30,
    "lieu": null,
    "lienVisio": null,
    "motifRefus": "Indisponible ce jour-là, merci de proposer la semaine suivante.",
    "compteRendu": null
  }
]
```

**Erreurs possibles (`application/problem+json`) :** `401`, `403`, `404`.

---

### `GET /api/etudiant/stage/observations`

Retourne la liste des observations et recommandations de l'encadrant, triées de la plus récente à la plus ancienne (`dateCreation DESC, id DESC` ; `[]` si aucune observation).

- **Méthode service appelée** : `StageService.consulterPourEtudiant(principal.getName()).observations()`
- **DTO de réponse** : `List<ObservationDTO>`

**Réponse `200 OK` (`application/json`) :**

```json
[
  {
    "id": 8,
    "type": "RECOMMANDATION",
    "contenu": "Pensez à compléter le diagramme de séquence.",
    "auteur": "Sami Ben Ali",
    "dateCreation": "2027-03-10T14:20:00"
  }
]
```

**Erreurs possibles (`application/problem+json`) :** `401`, `403`, `404`.

---

### `GET /api/etudiant/livrables`

Retourne les livrables déposés sur le stage de l'étudiant connecté, chacun incluant son historique d'avancement (`[]` si aucun livrable).

- **Méthode service appelée** : `StageService.consulterPourEtudiant(principal.getName()).livrables()`
- **DTO de réponse** : `List<LivrableDTO>`

**Réponse `200 OK` (`application/json`) :**

```json
[
  {
    "id": 3,
    "titre": "Rapport intermédiaire",
    "url": "https://drive.google.com/file/d/exemple/view",
    "description": "Version 1 incluant la conception UML.",
    "dateDepot": "2027-03-12T10:00:00",
    "etapeId": 10,
    "pourcentageCourant": 60,
    "avancements": [
      {
        "id": 15,
        "pourcentage": 60,
        "commentaire": "Implémentation de l'API REST et des tests MockMvc.",
        "difficultes": null,
        "dateDeclaration": "2027-03-18T11:15:00"
      }
    ]
  }
]
```

**Erreurs possibles (`application/problem+json`) :** `401`, `403`, `404` (aucun stage associé).

---

### `POST /api/etudiant/livrables`

Dépose un livrable sur le stage en cours de l'étudiant connecté. En-tête CSRF `X-XSRF-TOKEN` obligatoire.

- **Méthode service appelée** : `LivrableService.ajouter(request, principal.getName())`
- **DTO d'entrée** : `LivrableRequest` (`titre` obligatoire ≤ 255 car., `url` obligatoire ≤ 2048 car. commençant par `http://` ou `https://` — `javascript:` refusé, `description` facultative ≤ 4000 car., `etapeId` facultatif appartenant au même stage).
- **DTO de réponse** : `LivrableDTO`
- **En-tête de réponse** : `Location: /api/etudiant/livrables/{id}`

**Corps de requête :**

```json
{
  "titre": "Rapport intermédiaire",
  "url": "https://drive.google.com/file/d/exemple/view",
  "description": "Version 1 incluant la conception UML.",
  "etapeId": 10
}
```

**Réponse `201 Created` (`application/json`) :** objet `LivrableDTO` créé.

**Erreurs possibles (`application/problem+json`) :** `400` (validation / URL invalide / aucun stage en cours), `401`, `403` (rôle ou CSRF), `404` (étape absente du stage).

---

### `PUT /api/etudiant/livrables/{id}`

Met à jour un livrable appartenant au stage en cours de l'étudiant connecté. En-tête CSRF `X-XSRF-TOKEN` obligatoire.

- **Méthode service appelée** : `LivrableService.modifier(id, request, principal.getName())`
- **DTO d'entrée / réponse** : `LivrableRequest` → `LivrableDTO`

**Réponse `200 OK` (`application/json`) :** objet `LivrableDTO` mis à jour.

**Erreurs possibles (`application/problem+json`) :** `400` (validation / URL invalide / stage non en cours), `401`, `403` (`AccesRefuseException` si le livrable appartient à un autre étudiant, rôle ou CSRF), `404` (livrable ou étape introuvable).

---

### `DELETE /api/etudiant/livrables/{id}`

Supprime un livrable appartenant au stage en cours de l'étudiant connecté et son historique d'avancement. En-tête CSRF `X-XSRF-TOKEN` obligatoire.

- **Méthode service appelée** : `LivrableService.supprimer(id, principal.getName())`

**Réponse `204 No Content`** (corps vide).

**Erreurs possibles (`application/problem+json`) :** `401`, `403` (`AccesRefuseException` si le livrable appartient à un autre étudiant, rôle ou CSRF), `404` (livrable introuvable).

---

### `POST /api/etudiant/livrables/{livrableId}/avancements`

Déclare un avancement sur un livrable du stage en cours de l'étudiant connecté. Le pourcentage ne peut pas être inférieur au dernier pourcentage déclaré. En-tête CSRF `X-XSRF-TOKEN` obligatoire.

- **Méthode service appelée** : `AvancementService.declarer(livrableId, request, principal.getName())`
- **DTO d'entrée** : `AvancementRequest` (`pourcentage` entier obligatoire entre `0` et `100`, `commentaire` obligatoire ≤ 4000 car., `difficultes` facultatives ≤ 4000 car.).
- **DTO de réponse** : `AvancementDTO`
- **En-tête de réponse** : `Location: /api/etudiant/livrables/{livrableId}/avancements/{id}`

**Corps de requête :**

```json
{
  "pourcentage": 60,
  "commentaire": "Implémentation de l'API REST et des tests MockMvc.",
  "difficultes": "Ajustement de la gestion CSRF pour fetch()."
}
```

**Réponse `201 Created` (`application/json`) :**

```json
{
  "id": 15,
  "pourcentage": 60,
  "commentaire": "Implémentation de l'API REST et des tests MockMvc.",
  "difficultes": "Ajustement de la gestion CSRF pour fetch().",
  "dateDeclaration": "2027-03-18T11:15:00"
}
```

**Erreurs possibles (`application/problem+json`) :** `400` (validation / pourcentage décroissant / stage non en cours), `401`, `403` (`AccesRefuseException` si le livrable appartient à un autre étudiant, rôle ou CSRF), `404` (livrable introuvable).

---

### `POST /api/etudiant/etapes/{etapeId}/declaration`

Passe une étape `A_FAIRE` ou `REJETEE` du stage en cours au statut `DECLAREE`. L'encadrant peut ensuite la valider. Aucun corps de requête. En-tête CSRF `X-XSRF-TOKEN` obligatoire.

- **Méthode service appelée** : `AvancementService.declarerEtape(etapeId, principal.getName())`
- **DTO de réponse** : `EtapeDTO`

**Erreurs possibles (`application/problem+json`)** : `400` (étape déjà déclarée ou validée, stage non en cours), `401`, `403` (étape d'un autre étudiant, rôle ou CSRF), `404` (étape introuvable).

---

### `POST /api/etudiant/reunions`

Crée une demande de réunion (statut `DEMANDEE`) sur le stage en cours de l'étudiant connecté. Une seule demande peut être en attente à la fois. En-tête CSRF `X-XSRF-TOKEN` obligatoire.

- **Méthode service appelée** : `SuiviService.demanderReunion(request, principal.getName())`
- **DTO d'entrée** : `DemandeReunionRequest` (`objet` obligatoire ≤ 255 car., `ordreDuJour` facultatif ≤ 4000 car., `creneauSouhaite` facultatif — date/heure future).
- **DTO de réponse** : `ReunionDTO`
- **En-tête de réponse** : `Location: /api/etudiant/reunions/{id}`

**Corps de requête :**

```json
{
  "objet": "Point d'avancement sur la conception UML",
  "ordreDuJour": "Revue des diagrammes de séquence et des questions bloquantes.",
  "creneauSouhaite": "2027-03-25T14:00:00"
}
```

**Réponse `201 Created` (`application/json`) :**

```json
{
  "id": 12,
  "stageId": 1,
  "etudiant": "Yessine Ben Ameur",
  "objet": "Point d'avancement sur la conception UML",
  "ordreDuJour": "Revue des diagrammes de séquence et des questions bloquantes.",
  "origine": "ETUDIANT",
  "statut": "DEMANDEE",
  "dateDemande": "2027-03-20T10:15:00",
  "creneauSouhaite": "2027-03-25T14:00:00",
  "dateHeure": null,
  "dureeMinutes": 30,
  "lieu": null,
  "lienVisio": null,
  "motifRefus": null,
  "compteRendu": null
}
```

**Erreurs possibles (`application/problem+json`) :** `400` (validation / créneau passé / stage non en cours), `401`, `403` (rôle ou CSRF), `404` (aucun stage associé), **`409 Conflict`** (règle `DEMANDE_DEJA_EN_ATTENTE`).

**Exemple d'erreur `409 Conflict` (`application/problem+json`) :**

```json
{
  "type": "https://gestion-stages.iit.tn/problems/conflict",
  "title": "Conflit",
  "status": 409,
  "detail": "Une demande de réunion est déjà en attente.",
  "instance": "/api/etudiant/reunions",
  "timestamp": "2026-12-23T18:30:00Z"
}
```

---

### Exemple d'erreur `404 Not Found` (`application/problem+json`)

```json
{
  "type": "https://gestion-stages.iit.tn/problems/not-found",
  "title": "Ressource introuvable",
  "status": 404,
  "detail": "Aucun stage n'est actuellement associé à votre compte.",
  "instance": "/api/etudiant/stage",
  "timestamp": "2026-12-23T16:30:00Z"
}
```
