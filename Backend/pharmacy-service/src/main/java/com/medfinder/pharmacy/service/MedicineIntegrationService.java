package com.medfinder.pharmacy.service;

import com.medfinder.pharmacy.client.MedicineClient;
import com.medfinder.pharmacy.dto.PharmacyResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class MedicineIntegrationService {

    private static final Logger log = LoggerFactory.getLogger(MedicineIntegrationService.class);

    private final MedicineClient medicineClient;
    private final PharmacyService pharmacyService;
    private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;

    public MedicineIntegrationService(
            MedicineClient medicineClient,
            PharmacyService pharmacyService,
            CircuitBreakerFactory<?, ?> circuitBreakerFactory) {
        this.medicineClient = medicineClient;
        this.pharmacyService = pharmacyService;
        this.circuitBreakerFactory = circuitBreakerFactory;
    }

    public Map<String, Object> checkMedicineServiceSync() {
        return circuitBreakerFactory.create("pharmacyService").run(
                () -> {
                    Map<String, Object> response = medicineClient.hello();
                    Map<String, Object> result = new LinkedHashMap<>();
                    result.put("source", "pharmacy-service");
                    result.put("target", "medicine-service");
                    result.put("communication", "SYNCHRONOUS (OpenFeign)");
                    result.put("status", "UP");
                    result.put("medicineServiceResponse", response);
                    return result;
                },
                ex -> {
                    log.warn("Fallback sync MS1 -> MS2 (hello): {}", ex.getMessage());
                    Map<String, Object> fallback = new LinkedHashMap<>();
                    fallback.put("source", "pharmacy-service");
                    fallback.put("target", "medicine-service");
                    fallback.put("communication", "SYNCHRONOUS (OpenFeign)");
                    fallback.put("status", "DEGRADED");
                    fallback.put("message", "medicine-service est temporairement indisponible (fallback Resilience4j)");
                    return fallback;
                }
        );
    }

    public Map<String, Object> getPharmacyWithMedicine(Long pharmacyId, Long medicineId) {
        PharmacyResponse pharmacy = pharmacyService.getPharmacyById(pharmacyId);

        Map<String, Object> medicineInfo = circuitBreakerFactory.create("pharmacyService").run(
                () -> {
                    Map<String, Object> med = medicineClient.getMedicineById(medicineId);
                    Map<String, Object> res = new LinkedHashMap<>(med);
                    res.put("syncStatus", "OK");
                    return res;
                },
                ex -> {
                    log.warn("Fallback sync MS1 -> MS2 (medicineId={}): {}", medicineId, ex.getMessage());
                    Map<String, Object> degraded = new LinkedHashMap<>();
                    degraded.put("id", medicineId);
                    degraded.put("syncStatus", "DEGRADED");
                    degraded.put("message", "Détails du médicament indisponibles (fallback OpenFeign)");
                    return degraded;
                }
        );

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("pharmacy", pharmacy);
        result.put("medicine", medicineInfo);
        result.put("communication", "SYNCHRONOUS (MS1 -> MS2 via OpenFeign)");
        return result;
    }
}
