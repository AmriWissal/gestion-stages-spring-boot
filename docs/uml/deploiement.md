# S0-08 — Diagramme de déploiement (Docker Compose)

> **Source graphique :** [`deploiement.drawio`](deploiement.drawio) *(export PNG `docs/uml/deploiement.png` à générer depuis [app.diagrams.net](https://app.diagrams.net)).*

Ce diagramme représente fidèlement l'architecture d'exécution définie dans [`Dockerfile`](../../Dockerfile), [`docker-compose.yml`](../../docker-compose.yml), [`.env.example`](../../.env.example) et `src/main/resources/application*.yml`.

## Éléments déployés

| Composant | Détail technique réel |
|---|---|
| **Poste utilisateur** | Navigateur Web accédant aux vues SSR (`/admin`, `/enseignant`), à l'interface CSR étudiant (`/etudiant/index.html`) et à Swagger UI (`/swagger-ui.html`) via HTTP (`JSESSIONID` + `XSRF-TOKEN`). |
| **Service `app`** | Image construite en multi-stage (`maven:3.9-eclipse-temurin-21` → `eclipse-temurin:21-jre-alpine`), exécutée sous l'utilisateur non-root `stages`, fuseau `TZ=Africa/Tunis`, profil actif `SPRING_PROFILES_ACTIVE=dev`. Port publié : `${APP_PORT:-8080}:8080`. |
| **Service `db`** | Image `mysql:8.4`, base `gestion_stages`, `TZ=Africa/Tunis`. **Aucun port exposé vers la machine hôte** : joignable uniquement par `app` sur le réseau interne (`jdbc:mysql://db:3306/gestion_stages`). |
| **Réseau `interne`** | Réseau Docker privé isolant le trafic JDBC entre `app` et `db`. |
| **Volume `donnees-mysql`** | Volume nommé monté sur `/var/lib/mysql` pour conserver les données entre redémarrages (`docker compose down` le conserve ; `docker compose down -v` le supprime). |
| **Démarrage ordonné & santé** | `db` exécute `mysqladmin ping` (5 s, `start_period: 30s`, 20 essais). `app` démarre via `depends_on: db (condition: service_healthy)` et expose son propre `HEALTHCHECK` (`wget http://localhost:8080/login`). |
| **Variables `.env`** | `APP_PORT`, `DB_USERNAME`, `DB_PASSWORD`, `DB_ROOT_PASSWORD`, `DEMO_PASSWORD` (modèle : `.env.example`, fichier `.env` ignoré par Git). |
| **Tests & CI (hors Docker)** | GitHub Actions (`.github/workflows/ci.yml`) exécute `./mvnw -B -ntp verify` avec le profil `test` (H2 en mémoire `MODE=MySQL`), vérifie le seuil JaCoCo ≥ 70 % sur `service.impl`, puis valide `docker compose config -q` et `docker build`. |
