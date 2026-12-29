# notification-service
**MS5 · Notifications, messagerie et statistiques** · Microservice commun

| Équipe | Port | Technologies |
|---|---|---|
| Generation Z | 8085 | Python 3.12, FastAPI, MongoDB, RabbitMQ, Keycloak, Eureka |

## Rôle
- Transforme les événements RabbitMQ en notifications pour le patient, le pharmacien ou l'administrateur
- Garde le journal de tous les événements (`EventLog`)
- Messagerie entre un patient et une pharmacie
- Statistiques pour l'administrateur

## Interactions
| Avec | Comment |
|---|---|
| MS1, MS3, MS4 | Consomme `pharmacy.#`, `stock.#`, `reservation.#`, `alert.#` sur l'exchange `medfinder.events` |
| MS1 | Appel synchrone via Eureka pour connaître le pharmacien ; si MS1 est arrêté, l'annuaire local est utilisé |

`eventId` est unique dans le journal : un événement reçu deux fois ne crée qu'une notification.

## Contrat d'API
| Verbe | Endpoint | Accès | Codes |
|---|---|---|---|
| GET | `/api/v1/notifications?read=` | connecté | 200, 401 |
| PATCH | `/api/v1/notifications/{id}`, `/api/v1/notifications` | connecté | 200 ou 204, 401, 404 |
| DELETE | `/api/v1/notifications/{id}` | connecté | 204, 401, 404 |
| GET | `/api/v1/conversations` | connecté | 200, 401 |
| POST | `/api/v1/conversations` | PATIENT | 201, 401, 403, 404, 422, 503 |
| GET, POST | `/api/v1/conversations/{id}/messages` | participants | 200 ou 201, 401, 403, 404, 422 |
| GET | `/api/v1/events?type=`, `/api/v1/statistics` | ADMIN | 200, 401, 403 |

## Lancer
Avec tout le projet : `docker compose up --build -d` dans `Backend`.

Tests, sans MongoDB ni RabbitMQ :
```bash
pip install -r requirements-dev.txt
python -m pytest
```
Swagger via la Gateway : http://localhost:8086/swagger-ui.html, puis notification-service.
