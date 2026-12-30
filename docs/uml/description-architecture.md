# S0-07 — Organisation de l’application de gestion des stages

Ali Feki · Sprint 0 · Proposition à valider avec le diagramme de domaine #3 et la structure Java #9.

## Diagramme de paquetages

![Dépendances entre paquetages](paquetages.png)

Sous la racine `tn.iit.stages`, le domaine nommé `domain` dans le ticket correspond à `model.entity` et `model.enums` dans le README. Les entrées `web` et `api` correspondent à `controller.web` (sous-paquetages admin et enseignant) et `controller.api`. Ce choix évite de créer deux arborescences pour les mêmes responsabilités.

Les contrôleurs dépendent des contrats de `service`. Les classes de `service.impl` orchestrent les transactions et utilisent les interfaces de `repository`. Les mappers transforment les entités en DTO. Les formulaires SSR vont dans `dto.form`, les entrées REST dans `dto.request` et les réponses dans `dto.response`. Cette séparation permet de modifier une page sans exposer les relations JPA au navigateur.

La vue présente les dépendances principales. Les erreurs métier de `exception` sont traduites en message HTML ou en réponse JSON à la frontière HTTP. La configuration active les contrôles de sécurité. Le service doit aussi vérifier les droits sur le stage demandé. Aucune dépendance du métier vers un contrôleur ni aucun accès direct des contrôleurs aux repositories ne sont prévus.

## Diagramme de composants

![Accès SSR et CSR aux services communs](composants.png)

Un administrateur ou un enseignant soumet un formulaire à Spring MVC. Le serveur prépare le modèle et Thymeleaf produit la page HTML. Dans l’espace étudiant, JavaScript appelle l’API REST avec fetch et actualise la page à partir du JSON. Ces deux chemins utilisent les mêmes services au sein d’une seule application Spring Boot.

Par exemple, l’enseignant valide une étape via SuiviService. Lorsque l’étudiant recharge sa fiche, l’API consulte les données du même stage. Les deux interfaces utilisent ainsi un état commun en base, avec des droits différents. Spring Data JPA et Hibernate gèrent la persistance dans MySQL via JDBC.

Les flèches indiquent une dépendance, pas la chronologie des réponses. Le diagramme de séquence #5 détaille le déroulement de la validation. Le déploiement physique relève de la tâche #8.

## Points à vérifier en revue

- Comparer les noms Stage, EtapeStage, Role et StatutEtape au modèle #3.
- Reprendre les chemins des paquetages pour l’initialisation #9.
- Contrôler lors du développement que les contrôleurs utilisent les services et que les vues et réponses REST reçoivent uniquement des DTO pour les données métier.
