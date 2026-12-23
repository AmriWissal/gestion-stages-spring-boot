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
- **Anti-IDOR** : l'identité de l'étudiant provient exclusivement du `Principal` Spring Security. Aucun identifiant (`id`, `matricule`, `email`) n'est accepté en chemin, paramètre ou en-tête.
- **Protection CSRF** : active sur toutes les routes `/api/**`. Pour toute requête d'écriture (`POST`, `PUT`, `PATCH`, `DELETE`), lire le cookie non-HttpOnly `XSRF-TOKEN` et le transmettre dans l'en-tête HTTP `X-XSRF-TOKEN`.
- **Contrat d'erreur** : RFC 9457 (`ProblemDetail`, `Content-Type: application/problem+json`) avec les champs `type`, `title`, `status`, `detail`, `instance`, `timestamp`, et `errors` (`Map<String, String>`) pour les erreurs de validation ou de doublon.

### Codes HTTP standards

| Code | Signification |
|---|---|
| `200 OK` | Lecture ou mise à jour réussie |
| `400 Bad Request` | Données invalides ou règle métier non respectée |
| `401 Unauthorized` | Utilisateur non authentifié (`ProblemDetail`) |
| `403 Forbidden` | Rôle insuffisant ou jeton CSRF absent/invalide (`ProblemDetail`) |
| `404 Not Found` | Ressource introuvable (`ProblemDetail`) |
| `409 Conflict` | Doublon ou contrainte d'intégrité (`ProblemDetail`) |
| `500 Internal Server Error` | Erreur interne générique sans détail technique (`ProblemDetail`) |

## Vue d'ensemble des endpoints

| Méthode | URL | Rôle | Description | Ticket |
|---|---|---|---|---|
| `GET` | `/api/etudiant/profil` | `ETUDIANT` | Consulter le profil de l'étudiant connecté | #20 |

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

**Erreurs possibles (`application/problem+json`) :**

- `401 Unauthorized` : utilisateur non authentifié.
- `403 Forbidden` : utilisateur connecté avec un rôle autre que `ROLE_ETUDIANT`.
- `404 Not Found` : aucun compte étudiant trouvé pour le `Principal` connecté.

Exemple d'erreur `404 Not Found` :

```json
{
  "type": "https://gestion-stages.iit.tn/problems/not-found",
  "title": "Ressource introuvable",
  "status": 404,
  "detail": "Étudiant introuvable.",
  "instance": "/api/etudiant/profil",
  "timestamp": "2026-12-23T15:30:00Z"
}
```
