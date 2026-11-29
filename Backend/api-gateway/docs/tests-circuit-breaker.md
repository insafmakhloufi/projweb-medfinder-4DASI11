
# Tests Circuit Breaker — MS3 Stock-service

## 1. Objectifs

- Intégrer Resilience4j dans l'API Gateway.
- Protéger les appels vers le Stock-service.
- Implémenter un mécanisme de fallback.
- Simuler l'indisponibilité du microservice.
- Vérifier les états du Circuit Breaker.
- Valider la récupération automatique du service.

## 2. Environnement de test

| Application | Port |
|-------------|------|
| Eureka Server | 8761 |
| API Gateway | 8086 |
| Stock-service | 8083 |

Technologies utilisées :

- Spring Boot 3.5.6
- Spring Cloud 2025.0.0
- Spring Cloud Gateway WebFlux
- Eureka Discovery Client
- Resilience4j
- Spring Boot Actuator

## 3. Configuration du Circuit Breaker

### Dépendance Maven

```xml
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-circuitbreaker-reactor-resilience4j</artifactId>
</dependency>
```

### Paramètres utilisés

| Paramètre | Valeur |
|-----------|--------|
| Nom | stockCircuitBreaker |
| Type de fenêtre | COUNT_BASED |
| Taille de la fenêtre | 5 |
| Nombre minimal d'appels | 5 |
| Seuil d'échec | 50 % |
| Durée minimale en OPEN | 10 secondes |
| Appels autorisés en HALF_OPEN | 2 |
| Timeout | 3 secondes |

Le Circuit Breaker est appliqué à la route
dynamique du Stock-service.

Le fallback est accessible en interne via :

forward:/fallback/stock

## 4. Test 1 — Stock-service disponible

### Procédure

1. Démarrer Eureka Server.
2. Démarrer Stock-service.
3. Démarrer API Gateway.
4. Envoyer la requête suivante :

GET http://localhost:8086/api/v1/stocks/hello

### Réponse obtenue

```json
{
    "message": "hello I'm stock-service"
}
```

Résultat : succès.

La Gateway transmet normalement les requêtes
vers le Stock-service.

### Capture

![Service disponible](screenshots/05-service-available.png)

## 5. Test 2 — Stock-service indisponible

### Procédure

1. Arrêter le Stock-service depuis IntelliJ IDEA.
2. Laisser Eureka et API Gateway actifs.
3. Envoyer la même requête via la Gateway.

### Réponse obtenue

```json
{
    "service": "stock-service",
    "status": "UNAVAILABLE",
    "message": "Le service Stock est temporairement indisponible."
}
```

Statut HTTP configuré : 503 Service Unavailable.

Résultat : le mécanisme de fallback fonctionne
correctement.

### Capture

![Fallback](screenshots/06-fallback.png)

## 6. Test 3 — Ouverture du Circuit Breaker

Plusieurs requêtes sont envoyées pendant
l'indisponibilité du Stock-service.

Les événements sont consultés avec Actuator :

http://localhost:8086/actuator/circuitbreakerevents

### Événements observés

| Événement | Signification |
|-----------|---------------|
| ERROR | Échec d'un appel |
| FAILURE_RATE_EXCEEDED | Seuil d'échec atteint |
| CLOSED_TO_OPEN | Ouverture du circuit |
| NOT_PERMITTED | Appel bloqué par le circuit |

### Résultats

- 5 appels en échec.
- Taux d'échec initial de 100 %.
- Passage de CLOSED à OPEN.
- 2 appels bloqués après l'ouverture du circuit.
- Exécution du fallback.

Le Circuit Breaker empêche les appels répétés
vers le microservice indisponible.

### Capture

![Circuit ouvert](screenshots/07-circuit-open.png)

## 7. Test 4 — Récupération automatique

### Procédure

1. Redémarrer le Stock-service.
2. Vérifier son enregistrement dans Eureka.
3. Attendre l'actualisation du registre.
4. Envoyer de nouvelles requêtes via la Gateway.
5. Consulter les événements du Circuit Breaker.

L'API Gateway n'est pas redémarrée pendant ce test.

### Première tentative de récupération

Événements observés :

- OPEN_TO_HALF_OPEN
- ERROR
- SUCCESS
- HALF_OPEN_TO_OPEN

Un appel a échoué et un appel a réussi.

Le taux d'échec de 50 % a atteint le seuil
configuré, entraînant une nouvelle ouverture
du circuit.

### Deuxième tentative de récupération

Événements observés :

- OPEN_TO_HALF_OPEN
- SUCCESS
- SUCCESS
- HALF_OPEN_TO_CLOSED

Les deux appels de vérification ont réussi.

Le Circuit Breaker est revenu à l'état CLOSED.

### Réponse finale

```json
{
    "message": "hello I'm stock-service"
}
```

Résultat : récupération automatique validée.

### Capture

![Récupération du circuit](screenshots/08-circuit-recovery.png)

## 8. Bilan des tests

| Test | Résultat |
|------|----------|
| Intégration Resilience4j | Validé |
| Configuration Circuit Breaker | Validé |
| Service disponible | Validé |
| Simulation de panne | Validé |
| Mécanisme de fallback | Validé |
| Transition CLOSED_TO_OPEN | Validé |
| Blocage des appels | Validé |
| Transition OPEN_TO_HALF_OPEN | Validé |
| Transition HALF_OPEN_TO_CLOSED | Validé |
| Récupération automatique | Validé |

## 9. Conclusion

L'API Gateway assure le routage dynamique et
la résilience des communications avec le
Stock-service.

Resilience4j permet de détecter les défaillances,
de limiter les appels vers un service indisponible
et de fournir une réponse alternative grâce
au mécanisme de fallback.

Le retour automatique à l'état CLOSED a également
été validé après le redémarrage du Stock-service.

Les exigences relatives au Circuit Breaker
sont satisfaites pour le microservice Stock.

La validation concerne actuellement l'endpoint
de test /api/v1/stocks/hello.
