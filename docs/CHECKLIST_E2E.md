# Checklist E2E d'Intégration Backend + Frontend

Ce document consigne la vérification de l'intégration de bout en bout (E2E) entre le backend Spring Boot et le frontend React, avec le résultat de chaque étape du scénario utilisateur, les écarts détectés (KO) et les corrections appliquées.

---

## 1. Scénario E2E complet

| # | Étape du scénario | Statut initial | Cause de l'écart (KO) | Correction appliquée | Statut final |
|---|---|:---:|---|---|:---:|
| 1 | **Inscription CEO + entreprise**<br>`POST /api/auth/register` | KO (partiel) | URL API hardcodée dans `Register.jsx` (`http://localhost:8089`). Si le backend tournait sur un autre port ou sous variable d'environnement, l'inscription échouait. Stockage session partiel sans l'objet utilisateur. | Utilisation de `API_URL` centralisé basé sur `REACT_APP_API_URL`. Sauvegarde de la session avec `user: data.user` complet dans `localStorage`. | **OK** |
| 2 | **Connexion (Login)**<br>`POST /api/auth/login` | KO (partiel) | URL API hardcodée dans `Login.jsx`. L'objet utilisateur n'était pas persisté dans la session `localStorage`, risquant des régressions sur les composants consommant `user.id`. | Utilisation de `API_URL` importé d'`api.js`. Stockage de l'objet utilisateur `data.user` et mapping des rôles `ROLE_CEO` / `ROLE_CHEF` / `ROLE_EMPLOYEE`. | **OK** |
| 3 | **Création d'une équipe, d'un chef et d'employés**<br>`/api/admin/teams`, `/api/admin/chefs`, `/api/admin/employees` | **KO** | Absence des endpoints `POST /api/admin/chefs`, `POST /api/admin/employees`, `GET/POST /api/admin/teams` dans le contrôleur Spring Boot et dans `api.js`. Absence d'interface (modals) sur les pages `Chiefs.jsx` et `Employees.jsx`. | Implémentation de `adminTeams()` et `createTeam()` dans `WorkspaceApiService` ; exposition de `POST /api/admin/chefs`, `POST /api/admin/employees`, `GET/POST /api/admin/teams` dans `AdminApiController` ; ajout des fonctions dans `adminApi` (`api.js`) et des fenêtres modales de création dans `Chiefs.jsx` et `Employees.jsx`. | **OK** |
| 4 | **Création d'un projet avec client**<br>`/api/admin/clients`, `/api/admin/projets` | **KO** | Absence d'endpoint de gestion des clients (`GET/POST /api/admin/clients`). `Projects.jsx` ne proposait aucun modal pour créer un projet ni pour créer un client. | Ajout de `adminClients()` et `createClient()` dans `WorkspaceApiService` et `AdminApiController` ; ajout dans `adminApi` ; implémentation des modales « Nouveau client » et « Nouveau projet » dans `Projects.jsx` avec assignation client, chef et équipe. | **OK** |
| 5 | **Création d'une tâche par le chef**<br>`POST /api/chef/taches` | OK | Le modal de création de tâche (`ChefTasks`) et l'endpoint backend `createChefTask` étaient bien connectés avec le calcul de retard et assignation. | Vérifié fonctionnellement : liaison projet, membre d'équipe, priorité, statut et échéance conformes. | **OK** |
| 6 | **Employé : pointage, rapport, demande de congé**<br>`/api/employee/**` | OK | Les formulaires et boutons d'action de l'espace employé étaient fonctionnels : pointage d'arrivée avec calcul du seuil horaire (`POST /presences/pointer`), soumission de congé avec validation chevauchement (`POST /conges`), soumission de rapport avec tâches et problèmes (`POST /rapports`). | Vérifié fonctionnellement avec notifications automatiques envoyées au chef d'équipe. | **OK** |
| 7 | **Chef : validation du congé et du rapport**<br>`/api/chef/conges/**`, `/api/chef/rapports/**` | OK | Actions de décision du chef (`valider` et `refuser`) avec saisie de motif/commentaire opérationnelles, passage aux statuts `VALIDE` ou `REFUSE` et notification envoyée en retour à l'employé. | Vérifié fonctionnellement : cohérence des statuts d'entité et des libellés UI. | **OK** |
| 8 | **CEO : alertes, statistiques et dashboard à jour**<br>`/api/admin/dashboard`, `/api/admin/statistiques`, `/api/admin/alertes` | KO (partiel) | Bug critique dans `Alerts.jsx` : appel de `a.level?.toLower?.()` au lieu de `.toLowerCase()`, rendant le filtrage par niveau et par type inopérant. Configuration CORS trop restrictive (`localhost:3000` strict sans wildcard de port ni support de tous les headers). | Correction en `toLowerCase()` dans `Alerts.jsx`. Élargissement de la configuration CORS avec `allowedOriginPatterns` (`http://localhost:[*]`, `http://127.0.0.1:[*]`) et headers génériques `*`. | **OK** |

---

## 2. Revue technique détaillée des vérifications et corrections

### 2.1. Imports de mockData restants
- **Constat** : `src/data/mockData.js` résidait encore dans le projet mais n'était plus importé par aucun composant de production (`workflow_front/src`).
- **Correction** : Aucune dépendance applicative résiduelle ; tous les composants chargent leurs données exclusivement via `api.js` et les endpoints backend Spring Boot.

### 2.2. Types des identifiants (IDs string vs number)
- **Constat** : Les URLs REST et paramètres de routage React fournissent des chaînes (ex. `:id` dans React Router).
- **Correction** : Tous les IDs transmis aux méthodes d'API ou comparés à des entités numériques sont castés explicitement via `Number(id)` ou `Array.map(Number)` (ex: `chefApi.project(Number(id))`, `form.getAll("participants").map(Number)`, `projectId: Number(...)`).

### 2.3. Gestion d'erreur des appels API
- **Constat** : Le client `api.js` extrait le message d'erreur et les validations de champs renvoyés par l'API (`response.status`, `data.errors`). Certains formulaires CEO manquaient d'interception d'erreur.
- **Correction** :
  - Centralisation dans `api.js` avec propagation de l'objet d'erreur HTTP.
  - Gestion standardisée dans les hooks (`useFetch`, `ErrorState`).
  - Bloc `try / catch` et alertes utilisateur sur toutes les actions de création et modification (projets, clients, équipes, chefs, employés, tâches, congés, rapports, pointages).

### 2.4. Endpoints backend vs frontend
- **Ajouts backend (`AdminApiController`, `WorkspaceApiService`)** :
  - `GET /api/admin/teams` : liste des équipes de l'organisation courante.
  - `POST /api/admin/teams` : création d'équipe avec nom, couleur, description et chef associé.
  - `GET /api/admin/clients` : liste des clients de l'organisation courante.
  - `POST /api/admin/clients` : création de client (nom, secteur, ville).
  - `POST /api/admin/chefs` : création d'un chef d'équipe.
  - `POST /api/admin/employees` : création d'un collaborateur (salarié, freelance, stagiaire).
- **Ajouts frontend (`api.js`)** :
  - `adminApi.teams()`, `adminApi.createTeam(body)`
  - `adminApi.clients()`, `adminApi.createClient(body)`
  - `adminApi.createChef(body)`, `adminApi.createEmployee(body)`

### 2.5. Champs JSON et sérialisation
- Normalisation totale en `camelCase` entre les records DTO Spring Boot et les props React :
  - `onTime`, `productivity`, `health`, `projetsTotal`, `projetsEnRetard`, `activitesRecentes`.
  - `clientId`, `chefId`, `teamIds`, `dueDate`, `enRetard`, `dateCreation`.
  - Correction de l'appel erroné `a.level?.toLower?.()` dans `Alerts.jsx` en `a.level?.toLowerCase()`.

### 2.6. Erreurs CORS
- Dans `SecurityConfig.java`, remplacement de `allowedOrigins("http://localhost:3000")` par :
  ```java
  configuration.setAllowedOriginPatterns(List.of("http://localhost:[*]", "http://127.0.0.1:[*]"));
  configuration.setAllowedHeaders(List.of("*"));
  configuration.setExposedHeaders(List.of("Authorization"));
  ```
  Ceci garantit l'interopérabilité si React démarre sur le port 3000, 3001 ou via l'IP 127.0.0.1.

### 2.7. Rôles et autorisations
- Backend : `CustomUserDetails` attribue les rôles préfixés `ROLE_CEO`, `ROLE_CHEF`, `ROLE_EMPLOYEE`, `ROLE_STAGIAIRE`, `ROLE_FREELANCE`.
- `SecurityConfig` applique :
  - `/api/admin/**` -> `hasRole("CEO")`
  - `/api/chef/**` -> `hasRole("CHEF")`
  - `/api/employee/**` -> `hasAnyRole("EMPLOYEE", "STAGIAIRE", "FREELANCE")`
- Frontend : `getSessionRole()` sépare strictement les routes protégées `/dashboard`, `/chef` et `/employee`.

### 2.8. Mots de passe et secrets
- Aucun mot de passe utilisateur n'est stocké en clair (utilisation stricte de `BCryptPasswordEncoder`).
- Secret JWT externalisé via la variable d'environnement `APP_JWT_SECRET` (avec clé de secours 256 bits dédiée au profil de test/dev).

---

## 3. Validation des tests et builds

- **Backend** : `mvn test` (via `mvnw.cmd test`) :
  - `Tests run: 12, Failures: 0, Errors: 0, Skipped: 0` -> **BUILD SUCCESS**.
  - Validation du chargement du contexte Spring Boot, des règles de calcul de retard, des chevauchements de congés et des contrôles d'accès de sécurité par rôle.
- **Frontend** : `npm run build` :
  - Compilation Webpack / React Scripts sans erreur -> **Compiled successfully**.
