# API REST Workflow

Base URL : `http://localhost:8089`. Toutes les réponses JSON utilisent les noms camelCase. Les enums sont exposés en majuscules. Les ressources sont limitées à l'entreprise du JWT.

## Authentification

| Méthode | Endpoint | Accès | Description |
|---|---|---|---|
| POST | `/api/auth/login` | Public | Connexion `{ "email", "password" }`, retourne token et utilisateur |
| POST | `/api/auth/register` | Public | Inscription `CREER_ENTREPRISE` ou `REJOINDRE_ENTREPRISE` |
| GET | `/api/auth/me` | Authentifié | Utilisateur courant |
| GET | `/api/entreprises/public` | Public | Liste des entreprises |

Exemple login :

```json
POST /api/auth/login
{
  "email": "ceo@atlas-numerique.tn",
  "password": "AtlasCeo@2026"
}
```

Réponse :

```json
{
  "token": "<jwt>",
  "user": {
    "id": 1,
    "firstName": "Yassine",
    "lastName": "Belhadj",
    "email": "ceo@atlas-numerique.tn",
    "role": "CEO",
    "entrepriseId": 1,
    "equipeId": null
  }
}
```

## CEO `/api/admin/**`

| Méthode | Endpoint | Description |
|---|---|---|
| GET | `/api/admin/dashboard` | KPI dashboard CEO |
| GET | `/api/admin/statistiques` | Séries statistiques sur 12 mois |
| GET | `/api/admin/chefs?page=0&size=20&teamId=&status=` | Liste paginée des chefs |
| PATCH | `/api/admin/chefs/{id}/actif?actif=true` | Activer/désactiver un chef |
| GET | `/api/admin/employees?page=0&size=20&teamId=&status=&profile=` | Liste paginée des employés |
| PATCH | `/api/admin/employees/{id}/actif?actif=true` | Activer/désactiver un employé |
| GET | `/api/admin/projets?page=0&size=20` | Liste paginée des projets |
| POST | `/api/admin/projets` | Créer un projet |
| GET | `/api/admin/alertes?page=0&size=20` | Alertes CEO non archivées |
| PATCH | `/api/admin/alertes/{id}/lue` | Marquer une alerte lue |
| PATCH | `/api/admin/alertes/{id}/archivee` | Archiver une alerte |

Exemple projet :

```json
POST /api/admin/projets
{
  "name": "CRM sur mesure",
  "description": "Projet commercial",
  "clientId": 1,
  "chefId": 2,
  "teamIds": [1],
  "progress": 20,
  "start": "2026-10-01",
  "end": "2026-12-15",
  "status": "EN_COURS",
  "risk": "MOYEN"
}
```

## Chef `/api/chef/**`

| Méthode | Endpoint | Description |
|---|---|---|
| GET | `/api/chef/dashboard` | Dashboard opérationnel de l'équipe |
| GET | `/api/chef/equipe` | Membres et charge |
| GET | `/api/chef/projets` | Projets de l'équipe |
| GET | `/api/chef/projets/{id}` | Détail d'un projet de l'équipe |
| GET | `/api/chef/taches?page=0&size=20` | Tâches de l'équipe |
| PATCH | `/api/chef/taches/{id}/statut?status=FAIT` | Changer le statut |
| GET | `/api/chef/presences` | Présences de l'équipe |
| GET | `/api/chef/conges` | Demandes de congé de l'équipe |
| PATCH | `/api/chef/conges/{id}/valider` | Valider un congé |
| PATCH | `/api/chef/conges/{id}/refuser` | Refuser un congé |
| GET | `/api/chef/rapports` | Rapports de l'équipe |
| PATCH | `/api/chef/rapports/{id}/valider` | Valider un rapport |
| PATCH | `/api/chef/rapports/{id}/refuser` | Refuser un rapport |
| GET | `/api/chef/reunions` | Réunions de l'équipe |
| POST | `/api/chef/reunions` | Créer une réunion |
| GET | `/api/chef/conversations` | Conversations de l'équipe |
| POST | `/api/chef/conversations/{id}/messages` | Envoyer un message |
| GET | `/api/chef/notifications` | Notifications du chef |
| PATCH | `/api/chef/notifications/{id}/lue` | Marquer une notification lue |

## Employé `/api/employee/**`

| Méthode | Endpoint | Description |
|---|---|---|
| GET | `/api/employee/dashboard` | Dashboard personnel |
| GET | `/api/employee/projets` | Projets associés |
| GET | `/api/employee/projets/{id}` | Détail d'un projet associé |
| GET | `/api/employee/taches` | Tâches assignées |
| PATCH | `/api/employee/taches/{id}/statut?status=FAIT` | Modifier une tâche assignée |
| GET | `/api/employee/presences` | Historique des présences |
| POST | `/api/employee/presences/pointer?heure=08:55` | Pointer l'arrivée |
| GET | `/api/employee/conges` | Demandes personnelles |
| POST | `/api/employee/conges` | Soumettre une demande |
| GET | `/api/employee/rapports` | Rapports personnels |
| POST | `/api/employee/rapports` | Soumettre un rapport |
| GET | `/api/employee/reunions` | Réunions personnelles |
| GET | `/api/employee/conversations` | Conversations personnelles |
| POST | `/api/employee/conversations/{id}/messages` | Envoyer un message |
| GET | `/api/employee/notifications` | Notifications personnelles |
| PATCH | `/api/employee/notifications/{id}/lue` | Marquer une notification lue |
| PUT | `/api/employee/profil` | Modifier le profil personnel |

Exemple demande de congé :

```json
POST /api/employee/conges
{
  "type": "ANNUEL",
  "start": "2026-11-20",
  "end": "2026-11-24",
  "reason": "Vacances familiales"
}
```

Exemple rapport :

```json
POST /api/employee/rapports
{
  "projectId": 1,
  "date": "2026-11-19",
  "tasks": ["Finalisation du backlog"],
  "problems": ["Dépendance API en attente"]
}
```

## Erreurs

Toutes les erreurs utilisent :

```json
{
  "message": "Description lisible",
  "errors": {
    "champ": "Détail"
  }
}
```

Codes principaux : `400`, `401`, `403`, `404`, `409`.
