# medicine-service
**MS2 · Catalogue des médicaments** · Microservice individuel

| Responsable | Port | Base |
|---|---|---|
| Abdelhamid Ayadi | 8082 | PostgreSQL |

## Rôle
Médicaments et catégories, recherche par nom ou molécule active, génériques, indication d'ordonnance.

## Interactions
- Appelé par stock-service et reservation-service. S'il tombe : ajout au stock et réservation refusés (503).
- Événements : Aucun (service de référence).

## Contrat d'API
| Verbe | Endpoint | Accès | Codes |
|---|---|---|---|
| GET | `/api/v1/medicines?q=&categoryId=&page=&size=` | public | 200 |
| GET | `/api/v1/medicines/{id}` | public | 200, 404 |
| GET | `/api/v1/medicines/{id}/alternatives` | public | 200, 404 |
| POST | `/api/v1/medicines` | ADMIN | 201, 400, 401, 403, 404, 409 |
| PUT | `/api/v1/medicines/{id}` | ADMIN | 200, 400, 401, 403, 404, 409 |
| DELETE | `/api/v1/medicines/{id}` | ADMIN | 204, 401, 403, 404 |
| GET | `/api/v1/categories`, `/api/v1/categories/{id}` | public | 200, 404 |
| POST | `/api/v1/categories` | ADMIN | 201, 400, 401, 403, 409 |
| PUT | `/api/v1/categories/{id}` | ADMIN | 200, 400, 401, 403, 404, 409 |
| DELETE | `/api/v1/categories/{id}` | ADMIN | 204, 401, 403, 404, 409 |

stock-service et reservation-service lisent `id` et `name` dans `GET /api/v1/medicines/{id}` : ne pas les renommer.

## Diagrammes
- [Cas d'utilisation](../../Documentation/Diagrams/MS2-Medicaments/cas-utilisation.png)
- [Classes](../../Documentation/Diagrams/MS2-Medicaments/classes.png)
- [Séquence](../../Documentation/Diagrams/MS2-Medicaments/sequence.png)
- [Architecture](../../Documentation/Diagrams/MS2-Medicaments/architecture.png)

## Lancer avec Docker
Depuis le dossier `Backend`, medicine-service avec sa base, Eureka, la Gateway et Keycloak :

```bash
docker compose up --build -d medicine-service api-gateway
```

## Tests
```bash
mvnw.cmd clean test      # sans aucun outil démarré
```
Swagger via la Gateway : http://localhost:8086/swagger-ui.html, puis choisir medicine-service.
Collection Postman : `docs/medicine-service.postman_collection.json`
