# Frontend

Application React (Vite) : interface visiteur, patient, pharmacien et administrateur. Elle appelle seulement l'API Gateway et se connecte avec Keycloak (client public `medfinder-front`, code d'autorisation + PKCE).

| Page | Rôle | Microservices |
|---|---|---|
| Recherche, disponibilité, génériques | Tous | MS2, MS3, MS1 |
| Mes réservations, Mes alertes | PATIENT | MS4 |
| Réservations reçues, Stocks, Ma pharmacie | PHARMACIST | MS4, MS3, MS1 |
| Pharmacies, Catalogue, Statistiques | ADMIN | MS1, MS2, MS5 |
| Notifications | Tous les connectés | MS5 |
| Messages | PATIENT, PHARMACIST | MS5 |

## Lancer
- **Avec Docker** : `docker compose up --build -d` dans `Backend`, puis http://localhost:5173. nginx transmet `/api` à la Gateway.
- **En développement** (Gateway sur 8086, Keycloak sur 8180) : arrêter le conteneur `frontend`, puis `npm install` et `npm run dev`.

## Code
| Fichier | Rôle |
|---|---|
| `src/auth.js` | Connexion Keycloak, rôle de l'utilisateur |
| `src/api.js` | Appels à la Gateway avec le jeton, messages d'erreur |
| `src/ui.jsx` | Composants communs : page, formulaire, fenêtre, chargement |
| `src/App.jsx` | Menu et pages selon le rôle |
| `src/pages/` | Une page par écran |
