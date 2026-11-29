
# API Gateway — MedFinder

**API Gateway** · Infrastructure

| Responsable  | Port local | Base |
|--------------|------------|------|
| Jihed Khlifi | 8086       | –    |

## 1. Rôle

L'API Gateway constitue le point d'entrée unique du
front-end de MedFinder.

Elle assure actuellement :

- Le routage dynamique vers le Stock-service.
- La découverte des microservices avec Eureka.
- La répartition de charge avec Spring Cloud LoadBalancer.
- La gestion des défaillances avec Resilience4j.
- Le mécanisme de fallback en cas d'indisponibilité.
- La surveillance avec Spring Boot Actuator.

## 2. Technologies utilisées

| Technologie | Version |
|-------------|---------|
| Java (version cible) | 17 |
| Spring Boot | 3.5.6 |
| Spring Cloud | 2025.0.0 |
| Spring Cloud Gateway WebFlux | 4.3.0 |
| Eureka Discovery Client | 4.3.0 |
| Spring Cloud LoadBalancer | 4.3.0 |
| Resilience4j | Gérée par Spring Cloud |
| Maven | Gestion des dépendances |

## 3. Dépendances Maven

- spring-cloud-starter-gateway-server-webflux
- spring-cloud-starter-netflix-eureka-client
- spring-cloud-starter-loadbalancer
- spring-cloud-starter-actuator (Spring Boot)
- spring-cloud-starter-circuitbreaker-reactor-resilience4j
- spring-boot-starter-test

La dépendance Actuator utilisée dans le pom.xml est
`spring-boot-starter-actuator`.

## 4. Architecture et ports

| Application | Port |
|-------------|------|
| Eureka Server | 8761 |
| API Gateway | 8086 |
| Stock-service | 8083 |
| Stock-service (deuxième instance de test) | 8093 |

Le port initialement prévu pour l'API Gateway est 8080.
Le port 8086 est utilisé localement afin d'éviter un
conflit avec Oracle Listener.

## 5. Configuration Eureka

Fichier : `src/main/resources/application.properties`

```properties
spring.application.name=api-gateway
server.port=8086

eureka.client.service-url.defaultZone=http://localhost:8761/eureka/
eureka.client.register-with-eureka=true
eureka.client.fetch-registry=true
eureka.instance.prefer-ip-address=true
```

L'API Gateway s'enregistre dans Eureka et récupère
le registre des microservices disponibles.

## 6. Routage dynamique

```properties
spring.cloud.gateway.server.webflux.routes[0].id=stock-service
spring.cloud.gateway.server.webflux.routes[0].uri=lb://stock-service
spring.cloud.gateway.server.webflux.routes[0].predicates[0]=Path=/api/v1/stocks/**
```

| Route | Destination |
|-------|-------------|
| /api/v1/stocks/** | lb://stock-service |

L'utilisation de `lb://stock-service` permet de retrouver
dynamiquement les instances du Stock-service sans
utiliser une adresse IP ou un port fixe.

## 7. Load Balancing

Spring Cloud LoadBalancer utilise par défaut
l'algorithme Round Robin.

Deux instances du Stock-service ont été démarrées
sur les ports 8083 et 8093.

Les résultats observés sont :

- 7 requêtes envoyées.
- 7 réponses HTTP 200.
- 3 requêtes traitées par l'instance 8083.
- 4 requêtes traitées par l'instance 8093.
- Alternance des requêtes entre les deux instances.

## 8. Circuit Breaker — Resilience4j

Le Circuit Breaker protège l'API Gateway contre
les défaillances du Stock-service.

### Configuration du filtre

```properties
spring.cloud.gateway.server.webflux.routes[0].filters[0].name=CircuitBreaker
spring.cloud.gateway.server.webflux.routes[0].filters[0].args.name=stockCircuitBreaker
spring.cloud.gateway.server.webflux.routes[0].filters[0].args.fallbackUri=forward:/fallback/stock
```

### Configuration Resilience4j

```properties
resilience4j.circuitbreaker.instances.stockCircuitBreaker.slidingWindowType=COUNT_BASED
resilience4j.circuitbreaker.instances.stockCircuitBreaker.slidingWindowSize=5
resilience4j.circuitbreaker.instances.stockCircuitBreaker.minimumNumberOfCalls=5
resilience4j.circuitbreaker.instances.stockCircuitBreaker.failureRateThreshold=50
resilience4j.circuitbreaker.instances.stockCircuitBreaker.waitDurationInOpenState=10s
resilience4j.circuitbreaker.instances.stockCircuitBreaker.permittedNumberOfCallsInHalfOpenState=2

resilience4j.timelimiter.instances.stockCircuitBreaker.timeoutDuration=3s
```

### États du Circuit Breaker

- CLOSED : les requêtes sont transmises normalement.
- OPEN : les appels vers le microservice sont bloqués.
- HALF_OPEN : deux appels de vérification permettent
  de déterminer si le microservice est de nouveau disponible.

## 9. Mécanisme de fallback

Le contrôleur `FallbackController.java` est situé dans
le package `com.medfinder.apigateway.controller`.

Lorsque le Stock-service est indisponible, la Gateway
retourne une réponse personnalisée avec le statut HTTP 503.

```json
{
    "service": "stock-service",
    "status": "UNAVAILABLE",
    "message": "Le service Stock est temporairement indisponible."
}
```

Le fallback permet de gérer proprement les erreurs
sans retourner une exception technique brute au client.

## 10. Surveillance et logs

```properties
logging.level.org.springframework.cloud.gateway=DEBUG
logging.level.reactor.netty.http.client=DEBUG

management.endpoints.web.exposure.include=health,info,circuitbreakers,circuitbreakerevents
management.endpoint.health.show-details=always

resilience4j.circuitbreaker.instances.stockCircuitBreaker.registerHealthIndicator=true
```

Les événements du Circuit Breaker sont accessibles via :

http://localhost:8086/actuator/circuitbreakerevents

Les logs DEBUG et les endpoints Actuator sont activés
pour les tests locaux.

## 11. Démarrage du projet

Démarrer les applications depuis IntelliJ IDEA
dans l'ordre suivant :

1. EurekaServerApplication
2. StockServiceApplication
3. ApiGatewayApplication

### URLs de test

| Fonctionnalité | URL |
|----------------|-----|
| Eureka | http://localhost:8761 |
| Accès direct au Stock-service | http://localhost:8083/api/v1/stocks/hello |
| Accès via API Gateway | http://localhost:8086/api/v1/stocks/hello |
| Actuator Health | http://localhost:8086/actuator/health |
| Circuit Breakers | http://localhost:8086/actuator/circuitbreakers |
| Événements Circuit Breaker | http://localhost:8086/actuator/circuitbreakerevents |

## 12. Résultats des tests

- [x] Enregistrement de l'API Gateway dans Eureka.
- [x] Découverte dynamique du Stock-service.
- [x] Routage via le nom du microservice.
- [x] Démarrage de deux instances du Stock-service.
- [x] Validation du Load Balancing Round Robin.
- [x] Intégration de Resilience4j.
- [x] Configuration du Circuit Breaker.
- [x] Implémentation du fallback.
- [x] Simulation de l'indisponibilité du Stock-service.
- [x] Transition CLOSED_TO_OPEN.
- [x] Blocage des appels en état OPEN.
- [x] Transition OPEN_TO_HALF_OPEN.
- [x] Transition HALF_OPEN_TO_CLOSED.
- [x] Récupération automatique du service.

## 13. Documentation détaillée

- [Tests de routage et Load Balancing](docs/tests-stock-service.md)
- [Tests du Circuit Breaker](docs/tests-circuit-breaker.md)
- [Captures d'écran](docs/screenshots/)

## 14. Fonctionnalités prévues

- Intégration des autres microservices.
- Validation des jetons JWT avec Keycloak.
- Configuration OAuth2 Resource Server.
- Configuration CORS.
- Intégration avec Config Server.
- Restriction des routes internes du Stock-service.
- Documentation Swagger/OpenAPI.
- Harmonisation du port de la Gateway avec l'équipe.

## 15. Limites actuelles

La validation concerne l'endpoint de test
`/api/v1/stocks/hello`.

Les deux instances du Stock-service utilisent actuellement
des bases H2 en mémoire indépendantes. Une base partagée
sera nécessaire pour les futures opérations métier.

Les tests locaux ont été effectués avec Java 25,
bien que Java 17 soit la version cible du projet.

En production, l'exposition des endpoints Actuator
et le niveau des logs devront être adaptés.
