# Contexte

Application "Cadran / Workflow" de gestion de projets et d'équipes.

- Backend : Spring Boot (Java, JPA/Hibernate, MySQL, Lombok, Spring Security, jjwt 0.12.6), package `workflow.example.demo`, port 8089.
- Frontend : React 18 (Create React App), `react-router-dom` 6, JavaScript/JSX sans TypeScript.
- 3 rôles : CEO (admin), CHEF, EMPLOYEE/STAGIAIRE/FREELANCE (espace employé).

## Règles

1. Le frontend est la source de vérité fonctionnelle. Le backend s'adapte aux écrans et aux données du frontend, pas l'inverse.
2. Architecture backend en couches : controller → service → repository, DTO + mapper. Ne jamais exposer directement une entité JPA en JSON.
3. Toute réponse d'erreur est du JSON : `{ "message": "...", "errors": { "champ": "..." } }`, avec le bon code HTTP.
4. L'entreprise et l'utilisateur courant sont déduits du JWT (`SecurityContext`), jamais d'un paramètre envoyé par le client.
5. Noms JSON en camelCase, enums en MAJUSCULES côté API, libellés français gérés côté frontend.
6. Ne pas casser l'existant : adapter les classes en place avant d'en créer de nouvelles. Pas de refonte du design du frontend.
7. Après chaque modification, vérifier que le projet compile (`mvn -q compile` / `npm run build`) et corriger les erreurs.
