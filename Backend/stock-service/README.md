
# Stock-service — MS3
Jihed khlifi
## Informations générales

| Élément | Valeur |
|---|---|
| Projet | MedFinder |
| Microservice | MS3 — Stock-service |
| Responsable | Ferdaouas Oueslati |
| Port principal | 8083 |
| Port deuxième instance (test) | 8093 |
| Base de données | PostgreSQL (H2 pour les tests) |
| API Gateway | 8086 |
| Eureka Server | 8761 |

## 1. Rôle du microservice

Le Stock-service a pour objectif d'assurer la gestion
des stocks de médicaments dans les pharmacies :

- Gestion des quantités disponibles.
- Gestion des prix et des seuils de stock.
- Réapprovisionnement et historique des mouvements.
- Réservation des unités de médicaments.

Ces fonctionnalités représentent le périmètre métier
prévu du microservice.

## 2. Technologies utilisées pour cette partie

- Spring Boot
- Spring Cloud Gateway
- Netflix Eureka
- Spring Cloud LoadBalancer
- Resilience4j
- Spring Boot Actuator
- PostgreSQL, H2 pour les tests
- Maven
- Postman

## 3. Service Discovery avec Eureka

Le Stock-service s'enregistre auprès du serveur Eureka
avec le nom logique stock-service.

Configuration :

```properties
spring.application.name=stock-service
server.port=8083
```

Tableau de bord Eureka :

http://localhost:8761

## 4. Routage dynamique

Le Stock-service est accessible via l'API Gateway
grâce à une route dynamique basée sur son nom logique.

| Paramètre | Valeur |
|---|---|
| Route ID | stock-service |
| URI | lb://stock-service |
| Predicate | Path=/api/v1/stocks/** |

### Endpoint testé

Accès direct :

GET http://localhost:8083/api/v1/stocks/hello

Accès via API Gateway :

GET http://localhost:8086/api/v1/stocks/hello

Réponse obtenue :

```json
{
    "message": "hello I'm stock-service"
}
```

Les deux accès ont été testés avec succès.

## 5. Load Balancing

Deux instances du Stock-service ont été démarrées
sur les ports 8083 et 8093.

La deuxième instance est lancée avec l'option JVM :

```text
-Dserver.port=8093
```

Les deux instances sont enregistrées dans Eureka
sous le même nom logique.

Spring Cloud LoadBalancer utilise l'algorithme
Round Robin pour répartir les requêtes.

### Résultats du test

| Requête | Instance | Statut HTTP |
|---|---|---|
| 1 | 8093 | 200 |
| 2 | 8083 | 200 |
| 3 | 8093 | 200 |
| 4 | 8083 | 200 |
| 5 | 8093 | 200 |
| 6 | 8083 | 200 |
| 7 | 8093 | 200 |

Les sept requêtes ont réussi et leur alternance
est confirmée par les logs de l'API Gateway.

## 6. Circuit Breaker et Resilience4j

Un Circuit Breaker nommé stockCircuitBreaker
est configuré dans l'API Gateway afin de gérer
l'indisponibilité du Stock-service.

| Paramètre | Valeur |
|---|---|
| Type de fenêtre | COUNT_BASED |
| Taille de la fenêtre | 5 appels |
| Nombre minimal d'appels | 5 |
| Seuil d'échec | 50 % |
| Durée minimale en OPEN | 10 secondes |
| Appels autorisés en HALF_OPEN | 2 |
| Timeout | 3 secondes |

Les trois états du Circuit Breaker sont :

- CLOSED : fonctionnement normal.
- OPEN : blocage des appels.
- HALF_OPEN : vérification de la disponibilité.

## 7. Mécanisme de fallback

Lorsque le Stock-service est indisponible,
l'API Gateway retourne une réponse personnalisée.

Statut HTTP : 503 Service Unavailable.

```json
{
    "service": "stock-service",
    "status": "UNAVAILABLE",
    "message": "Le service Stock est temporairement indisponible."
}
```

Le fallback est implémenté dans le FallbackController
de l'API Gateway.

## 8. Surveillance et récupération automatique

Spring Boot Actuator permet de consulter les
événements du Circuit Breaker :

http://localhost:8086/actuator/circuitbreakerevents

Les événements suivants ont été observés :

- SUCCESS
- ERROR
- FAILURE_RATE_EXCEEDED
- CLOSED_TO_OPEN
- NOT_PERMITTED
- OPEN_TO_HALF_OPEN
- HALF_OPEN_TO_OPEN
- HALF_OPEN_TO_CLOSED

Le retour automatique à l'état CLOSED a été validé
après le redémarrage du Stock-service.

## 9. Tests réalisés

Les tests ont été réalisés avec Google Chrome,
Postman et les logs de l'API Gateway dans IntelliJ.

| Test | Résultat |
|---|---|
| Enregistrement Eureka | Validé |
| Accès direct au Stock-service | Validé |
| Routage dynamique | Validé |
| Découverte de deux instances | Validé |
| Load Balancing Round Robin | Validé |
| Simulation de panne | Validé |
| Fallback HTTP 503 | Validé |
| Ouverture du Circuit Breaker | Validé |
| Blocage des requêtes | Validé |
| Récupération automatique | Validé |


## 10. Captures et rapport de validation

Le rapport contient les preuves des tests réalisés
avec Chrome, Postman et les logs IntelliJ.

- [Rapport PDF complet des tests](docs/microservice_stocknew.pdf)


### Documentation technique complémentaire

- [Tests du Stock-service](../api-gateway/docs/tests-stock-service.md)
- [Tests du Circuit Breaker](../api-gateway/docs/tests-circuit-breaker.md)

## 11. Diagrammes UML

- [Cas d'utilisation](../../Documentation/Diagrams/MS3-Stocks/cas-utilisation.png)
- [Classes](../../Documentation/Diagrams/MS3-Stocks/classes.png)
- [Séquence](../../Documentation/Diagrams/MS3-Stocks/sequence.png)
- [Architecture](../../Documentation/Diagrams/MS3-Stocks/architecture.png)

## 12. Démarrage

Démarrer les applications dans IntelliJ IDEA :

1. Eureka Server — port 8761.
2. Stock-service — port 8083.
3. API Gateway — port 8086.

Pour tester le Load Balancing, démarrer également
la deuxième instance du Stock-service sur le port 8093.

## 13. CRUD du stock (semaine 5)

### Modèle

Entité `Stock` (table `stocks`) : `id`, `pharmacyId` (MS1), `medicineId` (MS2),
`quantity`, `price` (3 décimales), `alertThreshold`, `createdAt`, `updatedAt`.
Le couple (`pharmacyId`, `medicineId`) est unique. La réponse ajoute
`available` (quantité > 0) et `lowStock` (quantité <= seuil).

Organisation du code : `entity` → `repository` → `service` → `controller`,
avec des DTO (`StockRequest`, `StockUpdateRequest`, `StockResponse`) et
un `GlobalExceptionHandler` qui renvoie les erreurs au format Problem Details.

### Endpoints

| Verbe | Endpoint | Rôle | Codes |
|---|---|---|---|
| GET | `/api/v1/stocks?medicineId=` | Disponibilité d'un médicament (prix croissant) | 200 |
| GET | `/api/v1/stocks?pharmacyId=` | Stock d'une pharmacie | 200 |
| GET | `/api/v1/stocks/{id}` | Détail d'une ligne de stock | 200, 404 |
| POST | `/api/v1/stocks` | Ajouter un médicament au stock | 201, 400, 409 |
| PATCH | `/api/v1/stocks/{id}` | Modifier quantité, prix ou seuil | 200, 400, 404 |
| DELETE | `/api/v1/stocks/{id}` | Supprimer une ligne de stock | 204, 404 |

### Exemples (via la Gateway, port 8086)

```http
POST http://localhost:8086/api/v1/stocks
Content-Type: application/json

{ "pharmacyId": 4, "medicineId": 2, "quantity": 25, "price": 4.750, "alertThreshold": 5 }
```

```http
PATCH http://localhost:8086/api/v1/stocks/1
Content-Type: application/json

{ "quantity": 60 }
```

Erreur 409 (le médicament est déjà dans le stock de cette pharmacie) :

```json
{
  "type": "about:blank",
  "title": "Stock déjà existant",
  "status": 409,
  "detail": "Ce médicament (medicineId=1) est déjà dans le stock de la pharmacie (pharmacyId=1). ...",
  "instance": "/api/v1/stocks"
}
```

### Données de démonstration

`src/main/resources/data.sql` charge 6 lignes au démarrage (pharmacies 1 à 3,
médicaments 1 à 3). Console H2 : http://localhost:8083/h2-console
(JDBC URL `jdbc:h2:mem:stock_db`, utilisateur `sa`, sans mot de passe).

### Tests

`StockCrudTest` (13 tests MockMvc) couvre la création, les doublons (409),
la validation (400), la lecture, les filtres, la modification partielle
et la suppression. Lancement : `mvn test`.

À venir : vérification de la pharmacie et du médicament via OpenFeign (semaine 6),
mouvements de stock et réservation atomique des unités.

## 14. Déploiement cloud et Kubernetes

- Image publique : `docker pull jihed20044/stock-service:1.0`
- Test dans le cloud : GitHub Codespaces
- Kubernetes : manifestes dans `k8s/` (PostgreSQL, RabbitMQ, stock-service)

```bash
kubectl apply -f k8s/
kubectl config set-context --current --namespace=medfinder
kubectl rollout status deployment/stock-service --timeout=10m
kubectl scale deployment stock-service --replicas=3
kubectl get pods
```

| Notion | Où |
|---|---|
| Orchestration | Le Deployment garde le nombre de pods demandé |
| Load balancing | Le Service répartit les requêtes ; `/actuator/info` donne le nom du pod |
| Tolérance aux pannes | Pod supprimé : recréé. Sondes liveness et readiness |

API : http://localhost:8093/api/v1/stocks?medicineId=1

## Conclusion

L'intégration du Stock-service dans l'architecture
distribuée MedFinder a été validée à travers
le routage dynamique, le Service Discovery,
le Load Balancing et les mécanismes de résilience.

Les tests ont été effectués avec Chrome et Postman
sur l'endpoint /api/v1/stocks/hello.
