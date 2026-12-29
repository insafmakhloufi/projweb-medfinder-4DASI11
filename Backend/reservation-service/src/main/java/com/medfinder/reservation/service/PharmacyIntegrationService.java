package com.medfinder.reservation.service;

import com.medfinder.reservation.client.PharmacyClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class PharmacyIntegrationService {

    private static final Logger log = LoggerFactory.getLogger(PharmacyIntegrationService.class);

    private final PharmacyClient pharmacyClient;
    private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;

    public PharmacyIntegrationService(
            PharmacyClient pharmacyClient,
            CircuitBreakerFactory<?, ?> circuitBreakerFactory) {
        this.pharmacyClient = pharmacyClient;
        this.circuitBreakerFactory = circuitBreakerFactory;
    }

    public Map<String, Object> checkPharmacyHealthSync() {
        return circuitBreakerFactory.create("pharmacyClient").run(
                () -> {
                    Map<String, Object> response = pharmacyClient.helloPharmacy();
                    Map<String, Object> result = new LinkedHashMap<>();
                    result.put("source", "reservation-service");
                    result.put("target", "pharmacy-service");
                    result.put("communication", "SYNCHRONOUS (OpenFeign)");
                    result.put("status", "UP");
                    result.put("pharmacyServiceResponse", response);
                    return result;
                },
                ex -> {
                    log.warn("Fallback sync MS4 -> MS1 (helloPH): {}", ex.getMessage());
                    Map<String, Object> fallback = new LinkedHashMap<>();
                    fallback.put("source", "reservation-service");
                    fallback.put("target", "pharmacy-service");
                    fallback.put("communication", "SYNCHRONOUS (OpenFeign)");
                    fallback.put("status", "DEGRADED");
                    fallback.put("message", "pharmacy-service est indisponible (mode dégradé)");
                    return fallback;
                }
        );
    }

    public Map<String, Object> getPharmacySync(Long pharmacyId) {
        return circuitBreakerFactory.create("pharmacyClient").run(
                () -> {
                    Map<String, Object> pharmacy = pharmacyClient.getPharmacyById(pharmacyId);
                    Map<String, Object> result = new LinkedHashMap<>();
                    result.put("source", "reservation-service");
                    result.put("target", "pharmacy-service");
                    result.put("communication", "SYNCHRONOUS (OpenFeign)");
                    result.put("status", "OK");
                    result.put("pharmacy", pharmacy);
                    return result;
                },
                ex -> {
                    log.warn("Fallback sync MS4 -> MS1 (pharmacyId={}): {}", pharmacyId, ex.getMessage());
                    Map<String, Object> fallback = new LinkedHashMap<>();
                    fallback.put("source", "reservation-service");
                    fallback.put("target", "pharmacy-service");
                    fallback.put("communication", "SYNCHRONOUS (OpenFeign)");
                    fallback.put("status", "DEGRADED");
                    fallback.put("pharmacyId", pharmacyId);
                    fallback.put("pharmacyName", "Pharmacie indisponible (mode dégradé)");
                    fallback.put("message", "Impossible de récupérer la pharmacie : " + ex.getMessage());
                    return fallback;
                }
        );
    }
}
