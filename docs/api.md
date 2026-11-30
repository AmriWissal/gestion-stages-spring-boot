# Contrat d'API REST — Espace Étudiant (CSR)

> **Projet :** Gestion des stages et du suivi des étudiants (IIT — A.U. 2026/2027)  
> **Ticket :** S0-06 (#6) · **Socle technique :** S1-20 (#20 — `springdoc-openapi` / Swagger UI sur `/swagger-ui.html`)  
> **Contrôleur cible :** `tn.iit.stages.controller.api.EtudiantRestController`

---

## 1. Conventions générales et sécurité

### 1.1 Préfixe et format d'échange
- **URL de base :** `/api/etudiant`
- **Format des requêtes et réponses :** `application/json; charset=UTF-8`
- **Convention de nommage JSON :** `camelCase` (alignée sur les DTO Java `tn.iit.stages.dto.request` et `dto.response`).
- **Formats de dates (ISO-8601) :**
  - `LocalDate` : `YYYY-MM-DD` (ex. `2027-02-01`)
  - `LocalDateTime` : `YYYY-MM-DDTHH:mm:ss` (ex. `2026-12-15T14:30:00`)

### 1.2 Authentification et contrôle d'accès (Spring Security)
- **Mécanisme :** Session HTTP authentifiée via le formulaire `/login` (`ROLE_ETUDIANT` requis sur `/api/etudiant/**`).
- **Prévention IDOR (aucun ID étudiant dans l'URL) :** L'étudiant n'est jamais passé en paramètre d'URL. Le contrôleur injecte `java.security.Principal` et le service résout le stage actif à partir de `principal.getName()` (e-mail de l'utilisateur connecté).
- **Protection CSRF sur les requêtes d'écriture (`POST`) :** Le client CSR (`static/etudiant/api.js`) lit le cookie `XSRF-TOKEN` et transmet l'en-tête HTTP `X-XSRF-TOKEN` sur chaque requête `POST`.

---

## 2. Format d'erreur commun (`ProblemDetail` — RFC 9457)

Toutes les erreurs levées sous `/api/**` sont interceptées par `ApiExceptionHandler` (`@RestControllerAdvice`) et sérialisées au format standard Spring Boot 3 **`org.springframework.http.ProblemDetail`** (`Content-Type: application/problem+json`).

### Structure JSON standard
```json
{
  "type": "[https://stages.iit.tn/errors/validation-error](https://stages.iit.tn/errors/validation-error)",
  "title": "Erreur de validation des données",
  "status": 400,
  "detail": "Un ou plusieurs champs de la requête sont invalides.",
  "instance": "/api/etudiant/avancements",
  "timestamp": "2026-12-15T14:32:10",
  "errors": {
    "pourcentage": "Le pourcentage doit être compris entre 0 et 100",
    "description": "La description de l'avancement est obligatoire"
  }
}