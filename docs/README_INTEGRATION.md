# Guide d'Intégration & Déploiement Local

Ce document détaille la procédure complète pour installer, configurer et exécuter l'ensemble de l'application Workflow (Backend Spring Boot + Frontend React).

---

## 1. Prérequis système

| Composant | Version minimale | Rôle |
|---|---|---|
| **Java Development Kit (JDK)** | JDK 17+ (testé sous JDK 17 et JDK 26) | Exécution et compilation du backend Spring Boot |
| **MySQL Server** | MySQL 8.0+ | Base de données relationnelle principale |
| **Node.js & npm** | Node 18+ (avec npm 9+) | Compilation et serveur de développement React |
| **Apache Maven** | 3.9+ ou wrapper `mvnw` inclus | Gestion des dépendances et compilation Java |

---

## 2. Base de données MySQL

### 2.1. Création de la base
Connectez-vous à votre instance MySQL locale (via la CLI mysql, phpMyAdmin ou MySQL Workbench) et exécutez :

```sql
CREATE DATABASE IF NOT EXISTS workflow CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### 2.2. Configuration de connexion
Par défaut, `backend_workflow/demo/src/main/resources/application.properties` est configuré pour un utilisateur root sans mot de passe sur le port 3306 :

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/workflow?useSSL=false&serverTimezone=UTC
spring.datasource.username=root
spring.datasource.password=
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
```

Si vos identifiants MySQL diffèrent, définissez les variables d'environnement correspondantes ou modifiez le fichier.

---

## 3. Variables de configuration

### 3.1. Backend (`app.jwt.secret`)
Le backend utilise JSON Web Tokens (JJWT 0.12.6) signés en HMAC-SHA256. La clé doit faire au minimum **32 octets (256 bits)** sous forme encodée en Base64.

- Variable d'environnement : `APP_JWT_SECRET`
- Propriété Spring : `app.jwt.secret`

**Génération d'une clé Base64 sécurisée (PowerShell) :**
```powershell
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$bytes = New-Object byte[] 32
$rng.GetBytes($bytes)
$env:APP_JWT_SECRET = [Convert]::ToBase64String($bytes)
$rng.Dispose()
Write-Host "Clé JWT : $env:APP_JWT_SECRET"
```

> **Note :** Une clé de secours de test est fournie par défaut pour faciliter le démarrage rapide en environnement de test/développement.

### 3.2. Frontend (`REACT_APP_API_URL`)
Le frontend communique avec l'API backend via la variable `REACT_APP_API_URL`.

- Valeur par défaut : `http://localhost:8089`
- Vous pouvez définir un fichier `workflow_front/.env` :
```env
REACT_APP_API_URL=http://localhost:8089
```

---

## 4. Commandes de lancement

### 4.1. Lancement du Backend Spring Boot
Depuis la racine du projet :

```powershell
# 1. Se positionner dans le dossier backend
cd backend_workflow/demo

# 2. Exécuter avec le profil "dev" (charge le seed de données et initialise le schéma)
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```
*(Sur Linux/macOS : `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev`)*

Le backend sera disponible sur : **`http://localhost:8089`**

### 4.2. Lancement du Frontend React
Depuis un autre terminal :

```powershell
# 1. Se positionner dans le dossier frontend
cd workflow_front

# 2. Lancer le serveur de développement
npm start
```

Le frontend s'ouvrira automatiquement sur : **`http://localhost:3000`**

---

## 5. Comptes de démonstration (Seed profil `dev`)

Lorsque le backend est démarré avec `-Dspring-boot.run.profiles=dev`, le composant `DevDataSeeder` insère automatiquement l'entreprise **Atlas Numérique** et les comptes suivants (idempotent, stockés sous hash BCrypt) :

| Espace | Rôle | Email de connexion | Mot de passe | Description |
|---|---|---|---|---|
| **Administration** | CEO | `ceo@atlas-numerique.tn` | `AtlasCeo@2026` | Directeur Général : dashboard KPI, projets, chefs, collaborateurs, alertes |
| **Chef d'équipe** | CHEF | `amine.trabelsi@atlas-numerique.tn` | `AtlasChef@2026` | Responsable Équipe Alpha : validation congés, rapports, kanban des tâches, réunions |
| **Chef d'équipe** | CHEF | `sarra.benyoussef@atlas-numerique.tn` | `AtlasChef@2026` | Responsable Équipe Atlas |
| **Espace Collaborateur** | EMPLOYEE | `yasmine.kefi@atlas-numerique.tn` | `AtlasEmploye@2026` | Développeuse Front : pointage d'arrivée, rapports journaliers, demandes de congés |
| **Espace Collaborateur** | EMPLOYEE | `oussama.benamor@atlas-numerique.tn` | `AtlasEmploye@2026` | Développeur Backend |
| **Espace Collaborateur** | STAGIAIRE | `aymen.khelifi@atlas-numerique.tn` | `AtlasEmploye@2026` | Stagiaire |
| **Espace Collaborateur** | FREELANCE | `mariem.dridi@atlas-numerique.tn` | `AtlasEmploye@2026` | Consultante Freelance UI/UX |
| **Espace Collaborateur** | EMPLOYEE | `hedi.sassi@atlas-numerique.tn` | `AtlasEmploye@2026` | Ingénieur DevOps |

---

## 6. Tests et validation

### Tests unitaires et d'intégration backend :
```powershell
cd backend_workflow/demo
.\mvnw.cmd test
```
*Vérifie 12 tests automatisés (règles de congés, calcul des retards de tâches, sécurité MockMvc des routes CEO/Chef/Employé).*

### Build de production frontend :
```powershell
cd workflow_front
npm run build
```
*Génère les artefacts optimisés dans `workflow_front/build/`.*
