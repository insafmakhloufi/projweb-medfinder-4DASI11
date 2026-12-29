# MedFinder

> Trouver un médicament disponible dans une pharmacie proche, le réserver et être alerté de son retour en stock.

Mini-projet du module **AWD / MT-41 · Applications Web Distribuées** (2026-2027), architecture microservices.

## Équipe

| Membre | Microservice individuel | Partie commune |
|---|---|---|
|  Ferdaous Oueslati| MS1 · Pharmacies (`pharmacy-service`) | API Gateway, Swagger |
| Abdelhamid Ayadi | MS2 · Médicaments (`medicine-service`) | Keycloak, sécurité |
| Jihed Khlifi | MS3 · Stocks (`stock-service`) | Docker, RabbitMQ, pilotage MS5 |
| Insaf Makhloufi | MS4 · Réservations et alertes (`reservation-service`) | Eureka, Config Server |
| Toute l'équipe | MS5 · Notifications et statistiques (`notification-service`) | Microservice commun |

**Groupe :** Gen Z · **Classe :** 4DASI11 · **École :** ESPRIT

## Sujet

Un patient cherche un médicament : MedFinder lui indique les pharmacies proches qui l'ont en stock (prix, quantité), lui permet de le réserver avec un code de retrait, et le prévient automatiquement lorsqu'un médicament indisponible revient en stock. Les pharmaciens gèrent leur pharmacie, leurs stocks et les réservations ; l'administrateur valide les pharmacies, gère le catalogue et consulte les statistiques.

## Architecture

![Architecture](Documentation/Diagrams/Global/architecture-globale.png)

| Composant | Rôle | Port | Base |
|---|---|---|---|
| Frontend (React) | Interface web | 5173 | – |
| api-gateway | Point d'entrée unique, routage, circuit breaker | 8086 | – |
| eureka-server | Découverte des services | 8761 | – |
| Keycloak | Authentification, rôles PATIENT / PHARMACIST / ADMIN | 8180 | – |
| pharmacy-service (MS1) | Pharmacies, gardes, recherche par distance | 8081 | MySQL |
| medicine-service (MS2) | Catalogue, catégories, génériques | 8082 | PostgreSQL |
| stock-service (MS3) | Stocks par pharmacie, réservation d'unités | 8083 | PostgreSQL |
| reservation-service (MS4) | Réservations, alertes de retour en stock | 8084 | MySQL |
| notification-service (MS5) | Notifications, messagerie, journal d'événements, statistiques (Python, FastAPI) | 8085 | MongoDB |
| RabbitMQ | Événements asynchrones | 5673 / 15673 | – |

**Communication**
- Synchrone (OpenFeign + Resilience4j) : MS3 → MS1, MS2 ; MS4 → MS2, MS1, MS3.
- Asynchrone (RabbitMQ) : `stock.replenished` (MS3 → MS4, MS5), `reservation.*` et `alert.triggered` (MS4 → MS5), `stock.released` (MS4 → MS3), `pharmacy.*` (MS1 → MS3, MS4, MS5).

Le détail (contrats d'API, diagrammes de classes, scénarios, gestion des pannes) est dans [`Documentation/Dossier_technique_MedFinder.pdf`](Documentation/Dossier_technique_MedFinder.pdf) et les diagrammes par microservice dans [`Documentation/Diagrams`](Documentation/Diagrams).

## Structure du dépôt

```
Backend/        un projet Spring Boot par service (config-server, eureka-server, api-gateway, *-service)
Frontend/       application React
Documentation/  Diagrams/, Presentation/, Dossier_technique_MedFinder.pdf
```

## Lancement

Prérequis : Docker Desktop.

**Tout lancer avec Docker**
```bash
cd Backend
docker compose up --build -d
```
Comptes de démonstration (mot de passe = nom) : `patient1`, `pharmacien1`, `pharmacien2`, `admin1`.

**Lancer un service seul (développement)**, dans cet ordre : `eureka-server`, puis les microservices, puis `api-gateway`.
```bash
cd Backend/pharmacy-service
mvn spring-boot:run
```

**Front-end**
```bash
cd Frontend
npm install
npm run dev
```

| URL | Usage |
|---|---|
| http://localhost:5173 | Application |
| http://localhost:8761 | Tableau de bord Eureka |
| http://localhost:8180 | Console Keycloak |
| http://localhost:15673 | Console RabbitMQ |
| http://localhost:8086/swagger-ui.html | Swagger de tous les microservices, via la Gateway |

## Gestion de projet

- Tableau GitHub Projects : [lien]
- Branche `main` protégée, une branche par fonctionnalité, fusion par pull request relue.
- Commits : `feat(ms3): ...`, `fix(gateway): ...`, `docs: ...`

## État d'avancement

- [x] Semaine 4 : conception validée, projets créés
- [ ] Semaine 5 : CRUD, Gateway, Eureka, Config Server
- [ ] Semaine 6 : OpenFeign, circuit breaker
- [ ] Semaine 7 : RabbitMQ, MS5
- [ ] Semaine 8 : Keycloak
- [ ] Semaine 9 : Docker, front-end
- [ ] Semaine 10 : démonstration finale
