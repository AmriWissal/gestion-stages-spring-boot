# Contrat de l'API REST — Gestion des stages

Documentation de référence pour l'API REST consommée par le front JavaScript (CSR) de l'espace étudiant (`/api/etudiant/**`).

## Documentation interactive (OpenAPI / Swagger UI)

- **Swagger UI** : `/swagger-ui.html`
- **Spécification OpenAPI JSON** : `/v3/api-docs`
- **Périmètre scanné** : package `tn.iit.stages.controller.api` et chemins `/api/**` uniquement (les contrôleurs Thymeleaf SSR ne sont pas exposés).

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
| `POST` | `/api/etudiant/stage/avancements` *(prévu)* | `ETUDIANT` | Déclarer un avancement sur un livrable | #30 |
| `POST` | `/api/etudiant/stage/livrables` *(prévu)* | `ETUDIANT` | Déposer un livrable | #30 |
| `POST` | `/api/etudiant/stage/reunions` *(prévu)* | `ETUDIANT` | Demander une réunion à l'encadrant | #48 |

> **Alignement Sprint 3 (#30 / #48)** : les routes d'écriture pourront suivre le même préfixe `/api/etudiant/stage/...` pour rester cohérentes avec les routes de lecture de #27.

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

Retourne la liste des réunions et demandes de réunion (incluant les statuts `DEMANDEE` et `REFUSEE`), triées par `dateHeure, id` croissant (`[]` si aucune réunion).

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
