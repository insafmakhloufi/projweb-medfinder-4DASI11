package com.medfinder.reservation.controller;

import com.medfinder.reservation.event.PharmacyEvent;
import com.medfinder.reservation.event.PharmacyEventListener;
import com.medfinder.reservation.service.PharmacyIntegrationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/reservations")
@Tag(name = "Diagnostics", description = "Santé, communication synchrone (MS1) et événements asynchrones de reservation-service")
public class HelloController {

    private final PharmacyEventListener pharmacyEventListener;
    private final PharmacyIntegrationService pharmacyIntegrationService;

    @Value("${server.port}")
    private String port;

    public HelloController(
            PharmacyEventListener pharmacyEventListener,
            PharmacyIntegrationService pharmacyIntegrationService) {
        this.pharmacyEventListener = pharmacyEventListener;
        this.pharmacyIntegrationService = pharmacyIntegrationService;
    }

    @GetMapping("/hello")
    @Operation(summary = "Vérifier que reservation-service répond")
    public Map<String, String> hello() {
        return Map.of(
                "message", "hello I'm reservation-service",
                "port", port
        );
    }

    @GetMapping("/pharmacy-events")
    @Operation(summary = "Consulter les événements pharmacie reçus via RabbitMQ (asynchrone)")
    public List<PharmacyEvent> getReceivedPharmacyEvents() {
        return pharmacyEventListener.getReceivedEvents();
    }

    @GetMapping("/sync/pharmacy-health")
    @Operation(summary = "Tester la communication synchrone MS4 -> MS1 (OpenFeign)")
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
