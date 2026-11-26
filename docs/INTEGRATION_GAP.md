# Écarts d'intégration frontend / backend

## Périmètre et méthode

Analyse statique du frontend `workflow_front/` (package npm `workflow_admin`) et du backend `backend_workflow/demo/`. Le frontend charge `DB` depuis `src/data/mockData.js`, lit/écrit des copies locales avec `localStorage` et `saveDb()` ; aucune page n'appelle actuellement l'API (`fetch`/Axios absent). Les endpoints indiqués comme nécessaires sont des contrats cibles, sauf mention explicite d'un endpoint existant.

Le backend dispose de contrôleurs dans `controller/`, de services/repositories/mappers et des DTOs sous `model/dto/`. Des entités existent sans API (congés, rapports, événements, conversations, messages et notifications). Les réponses et noms de champs cités ci-dessous sont ceux visibles dans les sources ; aucun test d'exécution ou changement de code n'a été effectué.

## 1. Écrans, données, actions et endpoints

| Écran / page (route) | Données affichées | Actions utilisateur | Endpoint REST nécessaire | Existe déjà ? |
|---|---|---|---|---|
| Connexion (`/login`) | Email, mot de passe, rôle, profil de session | Se connecter, déconnexion, mot de passe oublié | `POST /api/auth/login` (email + mot de passe, JWT + profil/rôle) ; éventuellement `POST /api/auth/forgot-password` | **Non** — seul `POST /api/auth/register` existe ; le login actuel compare des identifiants de démonstration codés dans le frontend. |
| Dashboard CEO (`/dashboard`) | Projets, statuts, chefs, employés, séries statistiques, activités, alertes, risques | Réduire/afficher l'aperçu, naviguer aux alertes | `GET /api/dashboard/summary` et données paginées/filtrables `GET /api/projets`, `/api/alertes`, `/api/activites` | **Non** — pas de lecture des projets ni de service d'agrégats/activités/alertes. |
| Vue globale (`/vue-globale`) | Équipes, projets, employés, chefs, clients, avancement et tâches agrégés | Consultation | `GET /api/dashboard/overview` (ou agrégats dédiés) | **Non** — seule une lecture partielle des équipes/utilisateurs existe ; pas de clients ni d'agrégat. |
| Statistiques (`/statistiques`) | KPI et séries mensuelles (projets, productivité, ponctualité, retards), comparaison équipes | Consultation | `GET /api/statistiques` | **Non** — `stats` est une constante frontend ; aucun endpoint analytique. |
| Chefs (`/chefs`) | Profil, équipe, nombre de projets, téléphone, statut | Rechercher/filtrer, créer, modifier, supprimer | `GET/POST /api/chefs`, `PUT/DELETE /api/chefs/{id}` (ou gestion utilisateurs par rôle) | **Partiel** — `POST /api/users/allUsers` et `GET /api/users/allUsersByEquipeAndEntreprise/{idEntreprise}/{idEquipe}` lisent des utilisateurs ; aucun CRUD de chef, statut actif ou filtre sûr par rôle complet. |
| Employés (`/employees`) | Profil, équipe, projet actuel, statut | Rechercher/filtrer par équipe/profil/statut, créer, modifier, supprimer | `GET/POST /api/users`, `PUT/DELETE /api/users/{id}` | **Partiel** — les mêmes lectures utilisateur existent ; pas de CRUD employé ni de contrat de profil/statut/projet conforme. |
| Projets CEO (`/projets`) | Client, chef, équipe, échéance, statut, risque, progression | Rechercher et filtrer par statut/équipe/risque | `GET /api/projets` avec pagination/filtres | **Partiel** — création `POST /api/projets/newProject`, modification `PUT /api/projets/updateProject/{id}`, statut `PUT /api/projets/changeStatut/{id}?statut=...`, statuts `GET /api/projets/statuts` ; **aucun endpoint de liste/détail** (l'ancien `allProjets` est commenté). |
| Alertes CEO (`/alertes`) | Niveau, type, titre, description, projet, date relative, lu/archivé | Rechercher/filtrer, tout marquer lu, marquer lu, archiver | `GET /api/alertes`, `PATCH /api/alertes/{id}/read`, `PATCH /api/alertes/{id}/archive` | **Non** — entité `Notification` partiellement correspondante, aucun contrôleur. |
| Paramètres (CEO `/parametres`, chef `/chef/parametres`, employé `/employee/parametres`) | Profil, téléphone, thème, densité, couleur, société, fuseau, seuil de retard | Modifier/enregistrer profil et préférences, réinitialiser stockage local | `GET/PATCH /api/me`, `GET/PATCH /api/entreprise/parametres` ; préférences d'affichage éventuellement conservées côté navigateur | **Non** — profil et paramètres sont uniquement dans `localStorage`; le backend n'expose aucun paramètre utilisateur/entreprise. |
| Dashboard chef (`/chef`) | Membres, projets/tâches urgents, rapports, congés, réunions, activité | Accès rapide vers création/consultation des éléments | `GET /api/chef/dashboard` | **Partiel** — des lectures unitaires existent pour utilisateurs et tâches ; pas d'agrégat, rapports, congés, réunions et activités sans API. |
| Équipe chef (`/chef/equipe`) | Membres, poste, charge, projets, statut | Recherche, ajout/modification d'un membre | `GET /api/equipes/{id}/membres`, `POST/PUT /api/users` | **Partiel** — overview/ajout d'équipe et lectures utilisateurs existent (`/api/equipes/...`, `/api/users/...`) mais pas les opérations de membres attendues. |
| Projets chef et détail (`/chef/projets`, `/chef/projets/:id`) | Projets de l'équipe, client, échéance, statut, risque, progression, membres et tâches | Filtrer, créer un projet, ouvrir le détail | `GET /api/projets?equipeId=...`, `GET /api/projets/{id}`, `POST /api/projets` | **Partiel** — création/modification/statut existent sous d'autres noms et schémas ; aucune liste ni lecture d'un projet par ID. |
| Tâches chef (`/chef/taches`) | Kanban, tâche, projet, assigné, priorité, échéance, statut | Filtrer, créer/assigner, changer le statut | `GET /api/taches?equipeId=...`, `POST /api/taches`, `PATCH /api/taches/{id}` | **Partiel** — `POST /api/taches/create`, `GET /api/taches/projet/{projetId}`, `GET /api/taches/TacheEmploye/{employeId}`. Pas d'update de statut/priorité et les champs/valeurs ne coïncident pas. |
| Présences chef (`/chef/presences`) | Employé, date, heure et statut présent/retard/absent | Recherche, consultation | `GET /api/presences?equipeId=...` | **Non** — aucune entité de présence ni endpoint. |
| Congés chef (`/chef/conges`) | Demandes, dates, types, motif, statut, calendrier | Filtrer, valider/refuser avec motif | `GET /api/conges?equipeId=...`, `PATCH /api/conges/{id}` | **Non** — `DemandeConge` et son repository existent, mais aucun service/contrôleur. |
| Rapports chef (`/chef/rapports`) | Auteur, projet, date, travaux, problèmes, statut | Consulter, valider/refuser avec commentaire | `GET /api/rapports?equipeId=...`, `GET /api/rapports/{id}`, `PATCH /api/rapports/{id}/decision` | **Non** — `RapportJournalier` et repository existent, sans service/contrôleur ; son modèle ne porte pas les détails UI. |
| Réunions chef (`/chef/reunions`) | Calendrier, titre, date/heure, durée, projet, lieu, participants, description | Créer, modifier, naviguer par semaine | `GET/POST /api/reunions`, `PUT /api/reunions/{id}` | **Non** — `Evenement`/repository ne sont pas exposés et ne couvrent que partiellement le modèle réunion. |
| Messages chef (`/chef/messages`) | Conversations, participants, non lus, messages et heures | Choisir conversation, envoyer | `GET /api/conversations`, `GET/POST /api/conversations/{id}/messages` (WebSocket éventuel ensuite) | **Non** — entités/repositories `Conversation` et `Message` existent, sans endpoints. |
| Notifications chef (`/chef/notifications`) | Type, niveau, titre, message, date, lu/non lu | Filtrer, marquer lu | `GET /api/notifications`, `PATCH /api/notifications/{id}/read` | **Non** — entité et repository seuls, aucun contrôleur. |
| Dashboard employé (`/employee`) | Profil, tâches, projets, réunions, présence, congés, notifications | Navigation vers chaque espace | `GET /api/me/dashboard` | **Partiel** — tâches par ID utilisateur existent, mais aucune API de dashboard et l'identité est actuellement déterminée par email dans le mock. |
| Projets employé et détail (`/employee/projets`, `/employee/projets/:id`) | Projets assignés, statut, progression, échéance, responsable, tâches personnelles | Ouvrir un détail/naviguer | `GET /api/me/projets`, `GET /api/projets/{id}` | **Partiel** — `ProjetResponse` peut inclure des équipes/employés lors d'une réponse de création, mais il n'existe aucun endpoint de lecture de projet ou de projets du membre. |
| Tâches employé (`/employee/taches`) | Tâches affectées, projet, priorité, échéance, statut | Filtrer, changer l'avancement | `GET /api/me/taches`, `PATCH /api/taches/{id}/statut` | **Partiel** — `GET /api/taches/TacheEmploye/{employeId}` existe mais exige l'ID client ; aucun endpoint de changement de statut. |
| Calendrier employé (`/employee/calendrier`) | Échéances de tâches, réunions, congés par semaine | Naviguer de semaine | `GET /api/me/calendrier?du=...&au=...` | **Non** — aucune API unifiée ; les tâches sont récupérables par ID mais réunions/congés ne le sont pas. |
| Présences employé (`/employee/presences`) | Historique, compteurs présent/retard/absent | Consultation | `GET /api/me/presences` | **Non** — aucune entité/API de présence. |
| Congés employé (`/employee/conges`) | Ses demandes, type, dates, motif, décision | Soumettre une demande | `GET/POST /api/me/conges` | **Non** — entité/repository disponibles mais aucun contrôleur/service ; l'utilisateur doit être résolu depuis le JWT. |
| Réunions employé (`/employee/reunions`) | Réunions auxquelles il participe, date, durée, lieu, participants | Consultation | `GET /api/me/reunions` | **Non** — pas d'API ni de relation participants exploitable. |
| Messages employé (`/employee/messages`) | Conversations de l'employé et messages | Envoyer un message | `GET/POST /api/me/conversations/{id}/messages` | **Non** — modèle partiel présent, aucune API. |
| Notifications employé (`/employee/notifications`) | Notifications personnelles et état lu | Marquer comme lue | `GET /api/me/notifications`, `PATCH /api/notifications/{id}/read` | **Non** — entité partielle sans service/contrôleur. |

## 2. Correspondance des champs par collection `mockData`

Les IDs mock (`"p1"`, `"alpha"`, `"w1"`, etc.) sont des chaînes synthétiques et non les IDs de base. Les IDs d'entités JPA sont `Long`. Le mapper de contrat doit aussi résoudre les valeurs dénormalisées du mock (noms de projet/membre) depuis des identifiants stables.

| Collection | Champ frontend | Entité/champ backend correspondant | Manquant ? |
|---|---|---|---|
| `teams` | `id`, `name`, `color` | `Equipe.id: Long`, `Equipe.nomEquipe`, `description` ; membres par `User.equipe`, chef par `Equipe.chefEquipe` | **Partiel** — `name` est `nomEquipe`; `color` absent; ID string incompatible. |
| `clients` | `id`, `name`, `sector`, `city` | Aucun `Client`. `Entreprise` est l'entreprise/tenant; `AvisClient` représente un avis associé à un projet, pas le client du projet. | **Oui** — modèle et CRUD client absents; ne pas assimiler client à `Entreprise`. |
| `chefs` | `id`, `name`, `email`, `team`, `status`, `since`, `phone` | `User.id`, `firstName` + `lastName`, `email`, `equipeDirigee`/`equipe`, `dateEmbauche`, `telephone`, `role=CHEF` | **Partiel** — pas de `status`; conversion nom complet/équipe requise; ID string incompatible. |
| `employees` | `id`, `name`, `email`, `team`, `profile`, `project`, `status`, `phone`, `since` | `User.id`, `firstName` + `lastName`, `email`, `equipe`, `nomPoste`, `telephone`, `dateEmbauche`, `role`; liens projet via `Project.employee` et/ou `ProjetEmplyee` | **Partiel** — pas de statut actif/inactif ni de champ projet unique; rôle Salarié/Freelance/Stagiaire à harmoniser avec `Role`; ID string incompatible. |
| `projects` | `id`, `name`, `client`, `chef`, `team`, `progress`, `start`, `end`, `status`, `risk`, `tasks{done,doing,todo,late}` | `Project.id`, `titre`, `chefProjetId`, `equipes`, `dateDebut`, `dateFin`, `statut`; tâches via `Tache.projet`; signal de risque via `RisqueRetard` lié à une tâche | **Partiel** — `client` absent; `progress`, `risk` projet et compteurs `tasks` absents/à calculer; un projet peut avoir plusieurs équipes et le chef est un ID scalaire. |
| `alerts` | `id`, `level`, `type`, `title`, `desc`, `ago`, `project`, `read`, `archived` | `Notification.id`, `contenu`, `estLue`, `dateCreation`, `destinataire`; `RisqueRetard` contient un risque numérique lié à une tâche | **Partiel** — pas de type/niveau/titre/description/projet/archive; `ago` est une présentation dérivée à remplacer par date absolue. |
| `activities` | `icon`, `tone`, `text`, `meta`, `ago` | Aucun journal d'activité correspondant. `Evenement` est un événement planifié, pas un fil d'audit. | **Oui** — pas d'entité/endpoint de fil d'activité. |
| `tasks` | `id`, `title`, `projectId`, `projectName`, `assigneeId`, `assigneeName`, `teamId`, `status`, `priority`, `dueDate`, `owner` | `Tache.id`, `titre`, `projet` (`projetId`, `projetTitre` dans `TacheResponse`), `assignes[]`, `statut`, `dateFinPrevue`, `tempsEstime`, `tempsPasse`; équipe déductible via projet | **Partiel** — priorité et créateur/owner absents; statut à convertir; backend accepte plusieurs assignés tandis que le mock en porte un; noms projet/assigné à former côté API/mapper. |
| `leaveRequests` | `id`, `employeeId`, `employeeName`, `type`, `start`, `end`, `duration`, `reason`, `status` | `DemandeConge.id`, `utilisateur`, `dateDebut`, `dateFin`, `motif`, `statut` | **Partiel** — pas de type ni durée; noms/dates doivent être mappés; enum `APPROUVE` diffère de `Validé`; aucun endpoint. |
| `reports` | `id`, `employeeId`, `employeeName`, `projectId`, `projectName`, `date`, `tasks[]`, `problems[]`, `status` | `RapportJournalier.id`, `auteur`, `date`, `contenu`, `statutValidation`, `commentaireChef` | **Partiel** — aucune association projet ni champs structurés `tasks`/`problems`; décision sémantique du statut à définir; aucun endpoint. |
| `attendance` | `id`, `employeeName`, `teamId`, `date`, `time`, `status` | Aucune entité de présence/pointage. `User.dateEmbauche` et `Evenement` ne représentent pas un pointage. | **Oui** — entité, règles de pointage et endpoints absents. |
| `meetings` | `id`, `title`, `date`, `time`, `duration`, `participants[]`, `projectId`, `description`, `location` | `Evenement.id`, `titre`, `dateDebut`, `dateFin`, `type`, `estConfirme`, `utilisateur` | **Partiel** — date/heure/durée pourraient provenir de début/fin; pas de lien projet, liste de participants, lieu ou description dans `Evenement`; aucun endpoint. |
| `messages` | Conversation: `id`, `title`, `preview`, `unread`, `participants[]`; message: `id`, `sender`, `me`, `text`, `time` | `Conversation.id`, `type`, liens projet/équipe, `messages[]`; `Message.id`, `contenu`, `dateEnvoi`, `expediteur`, `conversation` | **Partiel** — pas de participants conversationnels, titre/aperçu/non-lu; `me` et heure sont des vues dérivées; aucune API. |
| `notifications` | `id`, `type`, `level`, `title`, `message`, `date`, `read` | `Notification.id`, `contenu`, `estLue`, `dateCreation`, `destinataire` | **Partiel** — type/niveau/titre séparés manquent; les champs date/lu/destinataire se mappent; aucune API. |
| `stats` | `months[]`, `total[]`, `done[]`, `active[]`, `late[]`, `productivity[]` | Pas d'entité ou DTO d'analytics. Certains totaux projets/tâches peuvent être dérivés de `Project`/`Tache`. | **Oui** — historique mensuel et productivité non disponibles; endpoint d'agrégation nécessaire. |

## 3. Incompatibilités de contrat

### Identifiants et relations

- **IDs** : tous les exemples de `mockData.js` utilisent des strings (`p1`, `alpha`, `w1`, `t1`, `cl1`), y compris les clés de relations. Les entités JPA utilisent `Long`. Prévoir une migration des références UI vers les IDs API ou une couche de normalisation typée ; ne pas convertir silencieusement les strings synthétiques en nombres.
- **Relations** : le mock exprime souvent une seule équipe, un chef ou un assigné par ID texte et dénormalise les noms. Le backend autorise plusieurs équipes et plusieurs utilisateurs sur un projet/tâche. Définir les cardinalités fonctionnelles attendues avant de façonner les DTOs.
- **Entreprise** : `/api/users/allUsers` reçoit `entreprise_id` et `ceo_id` dans le corps, et des routes d'équipes acceptent des IDs d'entreprise en URL/corps. Cela contredit l'identification du tenant et de l'utilisateur courant depuis le JWT/SecurityContext.

### Statuts et champs de statut

| Domaine | Valeurs frontend | Valeurs backend | Écart à résoudre |
|---|---|---|---|
| Projet | `En cours`, `En retard`, `Terminé` | `A_FAIRE`, `EN_COURS`, `EN_PAUSE`, `TERMINE` | Convention API en majuscules acceptable, mais `En retard` n'est pas un statut backend : le définir comme état calculé (date d'échéance + état non terminé) ou ajouter une valeur métier explicite. |
| Tâche | `À faire`, `En cours`, `En révision`, `Terminée`, `En retard` | `A_FAIRE`, `EN_COURS`, `FAIT`, `A_CORRIGER` | `Terminée` ↔ `FAIT` et `En révision` ↔ `A_CORRIGER` nécessitent des choix explicites; `En retard` est absent de l'enum et devrait normalement être calculé à partir de `dateFinPrevue`. |
| Congé | `En attente`, `Validé`, `Refusé` | `EN_ATTENTE`, `APPROUVE`, `REFUSE` | `Validé` n'est pas la traduction littérale d'`APPROUVE`; convenir d'une valeur canonique API et traduire côté UI. |
| Rapport | `À valider`, `Validé`, `Refusé` | `EN_ATTENTE`, `VALIDE`, `A_CORRIGER` | `À valider` peut correspondre à `EN_ATTENTE`; `Refusé` ne correspond pas exactement à `A_CORRIGER` (refus définitif vs demande de correction). |
| Utilisateur | `Actif`, `Inactif` | Aucun champ d'état dans `User` | Ajouter/définir un état utilisateur ; ne pas le déduire du rôle ou de la dernière connexion. |
| Risque/priorité | Risque projet `faible/moyen/élevé`; priorité tâche `Urgent/Haute/Moyenne/Faible` | Pourcentage de `RisqueRetard` par tâche; aucune priorité dans `Tache` | Concepts et échelles différents ; spécifier seuils/valeurs avant conversion. |

Les enums backend sont sérialisés par nom (`EnumType.STRING` sur les entités), alors que les libellés français affichés sont des libellés UI. Une traduction dédiée doit préserver les valeurs API en majuscules.

### Rôles, login et sérialisation

- `App.jsx` et le stockage local utilisent `admin`, `chef`, `employee`. Le backend `Role` contient `CEO`, `CHEF`, `EMPLOYEE`, `STAGIAIRE`, `FREELANCE`. La correspondance `admin → CEO`, `chef → CHEF`, `employee → EMPLOYEE/STAGIAIRE/FREELANCE` doit être formalisée et appliquée aux autorisations serveur, pas seulement au routage React.
- Le formulaire de connexion utilise **email** et rôle choisi côté client. Le backend `CustomUserDetailsService` recherche avec `UserRepository.findByUsername`; `RegisterRequest` demande à la fois `username` et `email`. Aucun endpoint de login, d'authentification email ou d'émission JWT n'est exposé.
- Le `pom.xml` déclare jjwt 0.12.6, mais la présence des dépendances ne fournit pas de flux JWT : aucun contrôleur login, service de génération/validation, filtre bearer ou extraction d'identité du token n'est présent dans le périmètre analysé.
- Le frontend attend des champs camelCase (`projectId`, `dueDate`, `employeeName`, etc.). Plusieurs contrats backend sont d'une autre forme : par exemple `AjoutProjetRequest` expose `date_debut`, `date_fin`, `nomProjet`; `AllUserResponse` expose `date_embauche`; les DTOs de réponse emploient `titre`, `statut`, `dateDebut`. Définir des DTOs d'intégration cohérents en camelCase au lieu d'exposer les entités.
- Les erreurs applicatives devraient être normalisées au format JSON `{ "message": "...", "errors": { "champ": "..." } }` avec un code HTTP adéquat ; aucun gestionnaire global dédié à ce contrat n'apparaît dans les contrôleurs/exceptions analysés.

## 4. Anomalies et risques backend constatés

1. **`@UniqueElements` sur `User.username`** : cette contrainte Hibernate Validator vérifie l'unicité des éléments d'une collection, pas l'unicité d'une valeur `String`. Elle ne garantit pas l'unicité des comptes ; utiliser une contrainte adaptée et une unicité de base de données.
2. **Double mapping possible de `projet_equipe`** : `Project.equipes` déclare une table de jointure `@ManyToMany` nommée `projet_equipe`, et `ProjectEquipe` mappe aussi une entité sur `@Table(name="projet_equipe")`. `ProjectService` persiste `ProjectEquipe`, tandis que la relation `Project.equipes` n'est pas remplie dans ce flux. Cela peut provoquer un conflit de schéma/écriture et une réponse `ProjetResponse` sans les équipes attendues. Choisir soit une relation join-table simple, soit une entité d'association unique.
3. **Endpoints en `permitAll`** : `SecurityConfig` rend accessibles sans authentification `/api/equipes/**`, `/api/users/**`, `/api/projets/**`, `/api/taches/**` et les routes d'authentification. Aucun contrôle de rôle/tenant ne protège les opérations métier ; les règles CEO/CHEF/employé sont seulement côté React.
4. **Pas de CORS explicite** : aucune config `CorsConfigurationSource`, `WebMvcConfigurer` ni `@CrossOrigin` n'est déclarée. Le navigateur bloquera les appels cross-origin, sauf configuration externe non visible dans le dépôt.
5. **Pas de login JWT effectif** : malgré jjwt, l'API n'expose que `/api/auth/register`; la configuration est stateless mais n'ajoute pas de filtre JWT. `UserDetailsService` charge par username, pas par l'email utilisé par le frontend. `AuthService.register` attribue systématiquement `Role.EMPLOYEE`, sans flux d'attribution contrôlé des autres rôles.
6. **Statuts congé et rapport à clarifier** : `StatutConge = EN_ATTENTE / APPROUVE / REFUSE`, `StatutRapport = EN_ATTENTE / VALIDE / A_CORRIGER`. Les valeurs UI `Validé`, `Refusé`, `À valider` ne se traduisent pas toutes en correspondances bijectives ; en particulier `REFUSE` n'existe pas pour les rapports.
7. **Entité JPA directement exposée** : `EquipeController.addEquipe` retourne `ResponseEntity<Equipe>`, contrairement au contrat DTO/mapper attendu. Les autres contrôleurs sont plus DTO-orientés mais exposent encore des schémas non alignés.
8. **Contexte de tenant fourni par le client** : IDs d'entreprise/utilisateur sont reçus dans paramètres/corps (ex. `AllUsersRequest`, `entrepriseId`, `employeId`). Après mise en place JWT, l'entreprise et l'utilisateur doivent être dérivés du `SecurityContext`; un endpoint personnel ne doit pas accepter un `employeId` arbitraire.
9. **Couverture REST très limitée** : absence d'endpoint de liste/détail projets et de contrôleur pour congés, rapports, événements, messages, notifications ; repositories seuls ne constituent pas une API. `Evenement` ne suffit pas à couvrir les attributs de réunion du frontend.
10. **Matchers redondants/mal alignés** : certains matchers explicites de `SecurityConfig` (`/api/formulairePourNouveauEquipe`, `/api/ListePourNouveauEquipe`, `/api/ListEquipeEtEmployeesSansEquipe/**`) ne reprennent pas le préfixe réel `/api/equipes/...`; ils sont actuellement masqués par le `permitAll("/api/equipes/**")` plus large.

## 5. Travaux ordonnés

Estimations relatives : **S** = petit, **M** = moyen, **L** = important. Elles couvrent l'implémentation et l'alignement fonctionnel, pas une durée calendaire.

### Backend d'abord

| Ordre | Travail | Taille |
|---:|---|:---:|
| 1 | Définir les contrats REST camelCase/DTO depuis les écrans, la correspondance des IDs/rôles/statuts et les cardinalités relationnelles (client, équipe, chef, affectés). | L |
| 2 | Implémenter login email + mot de passe et émission/validation JWT ; ajouter filtre bearer, identité/tenant depuis `SecurityContext`, CORS contrôlé et règles d'accès CEO/CHEF/EMPLOYEE. Retirer `permitAll` des routes métier. | L |
| 3 | Corriger les modèles de données fondamentaux : `@UniqueElements`, unicité utilisateur, mapping `ProjectEquipe` (une seule stratégie), client distinct de l'entreprise, état actif/inactif, priorité et modèle d'avancement/risque projet. | L |
| 4 | Exposer les lectures/CRUD d'équipes, utilisateurs/chefs/employés et projets ; retourner uniquement des DTOs paginables et remplacer les IDs entreprise/utilisateur fournis par le client par le contexte authentifié. | L |
| 5 | Compléter l'API des tâches : lecture par identité/équipe, création, modification de statut/priorité/affectation, suppression éventuelle ; préciser règles d'échéance et de retard. | M |
| 6 | Créer les services/contrôleurs de congés et rapports ; définir statuts de décision et persister motifs/commentaires et données détaillées utilisées par les écrans. | M |
| 7 | Définir et exposer présences/pointages, réunions/événements avec participants et projet, conversations/messages et notifications (y compris lu/non lu). | L |
| 8 | Ajouter les endpoints d'agrégats Dashboard/Vue globale/Statistiques/alertes/activités, après stabilisation des modèles opérationnels. | M |
| 9 | Uniformiser les erreurs JSON et codes HTTP ; supprimer toute exposition directe d'entité et valider les entrées DTO. | M |

### Frontend ensuite

| Ordre | Travail | Taille |
|---:|---|:---:|
| 1 | Ajouter un client API central (base URL, JWT, erreurs JSON, dates, enums) et remplacer la session de démonstration par le login réel ; conserver des routes protégées selon le rôle retourné par le serveur. | L |
| 2 | Remplacer `DB`/`saveDb()` et les données de `mockData.js` par les lectures API : utilisateurs/équipes/projets, puis tableaux de bord et collections opérationnelles. Définir un mode démo seulement s'il est explicitement requis. | L |
| 3 | Brancher les formulaires/actions de gestion CEO (chefs, employés, projets, alertes, paramètres) sur les opérations REST ; gérer chargement, erreurs de validation, confirmations et rafraîchissement des listes. | L |
| 4 | Brancher l'espace chef (équipe, projets, kanban tâches, décisions congés/rapports, présences, réunions, messages, notifications) sur les endpoints et filtrer les données par périmètre renvoyé par l'API. | L |
| 5 | Brancher l'espace employé (projets/tâches, calendrier, présence, congés, réunions, messages, notifications et profil) sur les endpoints `/api/me/...`, sans transmettre d'identifiant d'un autre utilisateur. | L |
| 6 | Remplacer les conversions ad hoc des statuts/risques par un module unique de traduction API ↔ libellés français, et remplacer les IDs mock string par les IDs retournés par l'API. | M |
| 7 | Remplacer les séries hardcodées par les agrégats backend et vérifier chaque écran/action contre le contrat retenu. | M |

## Fichiers principaux vérifiés

- Frontend : `workflow_front/src/data/mockData.js`, `workflow_front/src/App.jsx`, `workflow_front/src/components/Layout.jsx`, `workflow_front/src/pages/Login.jsx`, `Dashboard.jsx`, `Overview.jsx`, `Statistics.jsx`, `Chiefs.jsx`, `Employees.jsx`, `Projects.jsx`, `Alerts.jsx`, `Settings.jsx`, `ChefSpace.jsx`, `EmployeeSpace.jsx`.
- Backend : `backend_workflow/demo/src/main/java/workflow/example/demo/controller/`, `service/`, `repository/`, `mapper/`, `model/dto/`, `model/entity/`, `model/security/CustomUserDetailsService.java`, `config/SecurityConfig.java`; configuration Maven dans `backend_workflow/demo/pom.xml`.
