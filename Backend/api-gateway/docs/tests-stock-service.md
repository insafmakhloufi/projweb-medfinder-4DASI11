
# Tests API Gateway — MS3 Stock-service

## 1. Objectifs

- Vérifier l'intégration de l'API Gateway avec Eureka.
- Valider la découverte dynamique du Stock-service.
- Tester le routage via le nom logique du microservice.
- Vérifier le Load Balancing entre deux instances.

## 2. Environnement de test

| Application | Port |
|-------------|------|
| Eureka Server | 8761 |
| API Gateway | 8086 |
| Stock-service — Instance 1 | 8083 |
| Stock-service — Instance 2 | 8093 |

## 3. Test de l'enregistrement dans Eureka

Démarrer Eureka Server, Stock-service et API Gateway.

Accéder au tableau de bord :

http://localhost:8761

Résultat observé :

- API-GATEWAY : UP (1)
- STOCK-SERVICE : UP (1)

L'enregistrement des applications dans Eureka
a été effectué avec succès.

## 4. Test du routage dynamique

### Configuration de la route

```properties
spring.cloud.gateway.server.webflux.routes[0].id=stock-service
spring.cloud.gateway.server.webflux.routes[0].uri=lb://stock-service
spring.cloud.gateway.server.webflux.routes[0].predicates[0]=Path=/api/v1/stocks/**
```

### Test 1 — Accès direct

GET http://localhost:8083/api/v1/stocks/hello

### Test 2 — Accès via API Gateway

GET http://localhost:8086/api/v1/stocks/hello

### Réponse obtenue

```json
{
    "message": "hello I'm stock-service"
}
```

Les deux tests ont été réalisés avec succès
depuis le navigateur.

Le routage dynamique via l'API Gateway est validé.

## 5. Test du Load Balancing

### Démarrage de la deuxième instance

Une deuxième configuration d'exécution a été créée
dans IntelliJ IDEA.

Nom : StockServiceApplication-8093

VM options :

```text
-Dserver.port=8093
```

Les deux instances utilisent le même nom logique :

```properties
spring.application.name=stock-service
```

### Vérification dans Eureka

Résultat observé :

- API-GATEWAY : UP (1)
- STOCK-SERVICE : UP (2)

Les deux instances du Stock-service sont enregistrées
sur les ports 8083 et 8093.

### Activation des logs

Dans application.properties de l'API Gateway :

```properties
logging.level.org.springframework.cloud.gateway=DEBUG
logging.level.reactor.netty.http.client=DEBUG
```

### Exécution du test

Plusieurs requêtes ont été envoyées vers :

http://localhost:8086/api/v1/stocks/hello

La console de l'API Gateway permet d'identifier
l'instance sélectionnée pour chaque requête.

### Résultats observés

| Requête | Port sélectionné | Statut HTTP |
|---------|-----------------|-------------|
| 1 | 8093 | 200 OK |
| 2 | 8083 | 200 OK |
| 3 | 8093 | 200 OK |
| 4 | 8083 | 200 OK |
| 5 | 8093 | 200 OK |
| 6 | 8083 | 200 OK |
| 7 | 8093 | 200 OK |

### Bilan

| Indicateur | Résultat |
|------------|----------|
| Requêtes envoyées | 7 |
| Requêtes réussies | 7 |
| Requêtes échouées | 0 |
| Requêtes traitées sur 8083 | 3 |
| Requêtes traitées sur 8093 | 4 |
| Taux de réussite observé | 100 % |

L'alternance entre les deux instances confirme
le fonctionnement de l'algorithme Round Robin,
utilisé par défaut par Spring Cloud LoadBalancer.

## 6. Captures d'écran

### Enregistrement dans Eureka

![Eureka](screenshots/01-eureka-registration.png)

### Routage dynamique

![Routage dynamique](screenshots/02-dynamic-routing.png)

### Deux instances du Stock-service

![Deux instances](screenshots/03-stock-two-instances.png)

### Répartition des requêtes

![Load Balancing](screenshots/04-load-balancing.png)

## 7. Conclusion

Les tests réalisés valident :

- L'intégration de l'API Gateway avec Eureka.
- La découverte dynamique des instances.
- Le routage via le nom du microservice.
- La répartition de charge avec Round Robin.

Toutes les exigences relatives à la configuration
dynamique de l'API Gateway sont satisfaites
pour le Stock-service.

Cette validation concerne l'endpoint de test
/api/v1/stocks/hello.

Les deux instances utilisent actuellement des bases H2
en mémoire indépendantes. Une base partagée sera
nécessaire pour les futures opérations métier.
