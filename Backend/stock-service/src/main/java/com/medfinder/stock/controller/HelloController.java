package com.medfinder.stock.controller;

import com.medfinder.stock.event.PharmacyEvent;
import com.medfinder.stock.event.PharmacyEventListener;
import com.medfinder.stock.service.PharmacyIntegrationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/stocks")
@Tag(name = "Diagnostics", description = "Santé, communication synchrone (MS1) et événements asynchrones de stock-service")
public class HelloController {

    private final PharmacyEventListener pharmacyEventListener;
    private final PharmacyIntegrationService pharmacyIntegrationService;

    public HelloController(
            PharmacyEventListener pharmacyEventListener,
            PharmacyIntegrationService pharmacyIntegrationService) {
        this.pharmacyEventListener = pharmacyEventListener;
        this.pharmacyIntegrationService = pharmacyIntegrationService;
    }

    @GetMapping("/hello")
    @Operation(summary = "Vérifier que stock-service répond")
    public Map<String, String> hello() {
        return Map.of("message", "hello I'm stock-service");
    }

    @GetMapping("/pharmacy-events")
    @Operation(summary = "Consulter les événements pharmacie reçus via RabbitMQ (asynchrone)")
    public List<PharmacyEvent> getReceivedPharmacyEvents() {
        return pharmacyEventListener.getReceivedEvents();
    }

    @GetMapping("/sync/pharmacy-health")
    @Operation(summary = "Tester la communication synchrone MS3 -> MS1 (OpenFeign)")
    public Map<String, Object> checkPharmacyHealthSync() {
        return pharmacyIntegrationService.checkPharmacyHealthSync();
    }

    @GetMapping("/pharmacy/{pharmacyId}")
    @Operation(summary = "Récupérer une pharmacie depuis MS1 en synchrone (OpenFeign + mode dégradé)")
    public Map<String, Object> getPharmacyFromMs1(
            @Parameter(description = "ID de la pharmacie dans MS1", example = "1")
            @PathVariable Long pharmacyId) {
        return pharmacyIntegrationService.getPharmacySync(pharmacyId);
    }
}
