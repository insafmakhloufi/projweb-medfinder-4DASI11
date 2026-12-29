package com.medfinder.pharmacy.controller;

import com.medfinder.pharmacy.service.MedicineIntegrationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/pharmacies")
@Tag(name = "4. Communications Synchrones", description = "Appels synchrones OpenFeign + Resilience4j vers MS2 (medicine-service)")
public class PharmacySyncController {

    private final MedicineIntegrationService medicineIntegrationService;

    public PharmacySyncController(MedicineIntegrationService medicineIntegrationService) {
        this.medicineIntegrationService = medicineIntegrationService;
    }

    @GetMapping("/sync/medicine-health")
    @Operation(summary = "Tester la communication synchrone MS1 -> MS2 (medicine-service)")
    public ResponseEntity<Map<String, Object>> checkMedicineService() {
        return ResponseEntity.ok(medicineIntegrationService.checkMedicineServiceSync());
    }

    @GetMapping("/{id}/medicines/{medicineId}")
    @Operation(summary = "Récupérer une pharmacie et vérifier un médicament dans MS2 (OpenFeign)")
    public ResponseEntity<Map<String, Object>> getPharmacyWithMedicine(
            @Parameter(description = "ID de la pharmacie", example = "1")
            @PathVariable Long id,
            @Parameter(description = "ID du médicament dans MS2", example = "1")
            @PathVariable Long medicineId) {
        return ResponseEntity.ok(medicineIntegrationService.getPharmacyWithMedicine(id, medicineId));
    }
}
