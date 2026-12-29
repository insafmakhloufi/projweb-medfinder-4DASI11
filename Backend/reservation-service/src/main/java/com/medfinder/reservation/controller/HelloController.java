package com.medfinder.reservation.controller;

import com.medfinder.reservation.event.PharmacyEvent;
import com.medfinder.reservation.event.PharmacyEventListener;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/reservations")
@Tag(name = "Diagnostics", description = "Endpoint de test de santé et événements asynchrones de reservation-service")
public class HelloController {

    private final PharmacyEventListener pharmacyEventListener;

    @Value("${server.port}")
    private String port;

    public HelloController(PharmacyEventListener pharmacyEventListener) {
        this.pharmacyEventListener = pharmacyEventListener;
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
    @Operation(summary = "Consulter les événements pharmacie reçus via RabbitMQ")
    public List<PharmacyEvent> getReceivedPharmacyEvents() {
        return pharmacyEventListener.getReceivedEvents();
    }
}
