# reservation-service
**MS4 · Réservations et alertes** · Microservice individuel

| Responsable | Port | Base |
|---|---|---|
| Insaf Makhloufi | 8084 | MySQL |

## Rôle
Réservations et codes de retrait, suivi des états, expiration automatique, alertes de retour en stock.

## Interactions
| Appel | Pourquoi | Si le service tombe |
|---|---|---|
| MS4 → MS1 `GET /api/v1/pharmacies/{id}` | Pharmacie active, nom, pharmacien propriétaire | Réservation : mode dégradé. Actions du pharmacien : 503 |
| MS4 → MS2 `GET /api/v1/medicines/{id}` | Le médicament existe, son nom | 503, réservation refusée |
| MS4 → MS3 `POST /internal/v1/stocks/reservations` | Réserver les quantités, lire le prix | 409 si stock insuffisant, 503 si panne : rien n'est enregistré |

Événements RabbitMQ, exchange topic `medfinder.events` :

| Clé | Sens |
|---|---|
| `reservation.created`, `.updated`, `.accepted`, `.refused`, `.ready`, `.picked_up`, `.cancelled`, `.expired` | Publiés, lus par MS5 |
| `alert.triggered` | Publié, lu par MS5 |
| `stock.released` | Publié : MS3 rend les quantités |
| `stock.replenished` | Reçu de MS3 : déclenche les alertes |
| `pharmacy.#` | Reçus de MS1 |

`stock.released` passe par la table `stock_releases` (outbox) : si RabbitMQ est arrêté, il est renvoyé plus tard.

## Contrat d'API
| Verbe | Endpoint | Accès | Codes |
|---|---|---|---|
| POST | `/api/v1/reservations` | PATIENT | 201, 400, 401, 403, 404, 409, 503 |
| GET | `/api/v1/reservations?status=` | PATIENT (les siennes) | 200, 401 |
| GET | `/api/v1/reservations?pharmacyId=` | PHARMACIST propriétaire | 200, 401, 403, 503 |
| GET | `/api/v1/reservations/{id}` | Patient, pharmacien concerné, ADMIN | 200, 401, 403, 404 |
| PUT | `/api/v1/reservations/{id}` | PATIENT, si PENDING | 200, 400, 403, 404, 409, 503 |
| DELETE | `/api/v1/reservations/{id}` | PATIENT, si PENDING (devient CANCELLED) | 204, 403, 404, 409 |
| PATCH | `/api/v1/reservations/{id}/status` | PHARMACIST propriétaire | 200, 400, 403, 404, 409, 503 |
| POST | `/api/v1/alerts` | PATIENT | 201, 400, 404, 409, 503 |
| GET | `/api/v1/alerts` | PATIENT, ou PHARMACIST avec `?pharmacyId=` | 200, 401, 403 |
| DELETE | `/api/v1/alerts/{id}` | PATIENT | 204, 404 |

Statuts : `PENDING` → `ACCEPTED` → `READY` → `PICKED_UP`, ou `REFUSED` / `CANCELLED`.
Le retrait demande le code `MF-...`, visible seulement par le patient.
Une réservation `PENDING` ou `READY` sans changement depuis 48 h est annulée et le stock est rendu.

Limite : un PUT réserve les nouvelles quantités avant de rendre les anciennes. Il peut donc répondre 409
si le stock restant ne couvre pas toute la nouvelle demande.

## Diagrammes
- [Cas d'utilisation](../../Documentation/Diagrams/MS4-Commandes/cas-utilisation.png)
- [Classes](../../Documentation/Diagrams/MS4-Commandes/classes.png)
- [Séquence](../../Documentation/Diagrams/MS4-Commandes/sequence.png)
- [Architecture](../../Documentation/Diagrams/MS4-Commandes/architecture.png)

## Modèle
`Order` 1 — 1..* `OrderLine`, et `StockAlert`, comme dans le diagramme de classes global. Les adresses restent en
`/api/v1/reservations`, car la Gateway est configurée ainsi. `Order` est un mot réservé en SQL : la table s'appelle `orders`.

## Lancer avec Docker
Depuis le dossier `Backend`, avec Eureka, la Gateway, Keycloak, RabbitMQ, PostgreSQL, MySQL, stock et réservation :

```bash
docker compose up --build -d
```

## Lancer et tester sans Docker
Base MySQL `reservation_db`, créée automatiquement (XAMPP : `root` sans mot de passe ; sinon `DB_USERNAME`, `DB_PASSWORD`).
Keycloak : realm `medfinder` sur le port 8180 (`stock-service/docker/keycloak/medfinder-realm.json`).

```bash
mvnw.cmd test                 # sans aucun outil démarré
mvnw.cmd spring-boot:run      # avec Eureka, MS1, MS2, MS3, RabbitMQ et Keycloak
```

Tant que l'API de MS2 n'est pas prête, le profil `demo` simule MS1 et MS2 (à activer aussi dans stock-service) :
`-Dspring.profiles.active=demo`

Swagger : http://localhost:8084/swagger-ui.html
Collection Postman : `docs/reservation-service.postman_collection.json` (passe par la Gateway, port 8086)
