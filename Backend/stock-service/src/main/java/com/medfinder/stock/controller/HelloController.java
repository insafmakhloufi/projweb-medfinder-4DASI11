package com.medfinder.stock.controller;

import com.medfinder.stock.event.PharmacyEvent;
import com.medfinder.stock.event.PharmacyEventListener;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/stocks")
@Tag(name = "Diagnostics", description = "Endpoint de test de santé et événements asynchrones de stock-service")
public class HelloController {

    private final PharmacyEventListener pharmacyEventListener;

    public HelloController(PharmacyEventListener pharmacyEventListener) {
        this.pharmacyEventListener = pharmacyEventListener;
    }

    @GetMapping("/hello")
    @Operation(summary = "Vérifier que stock-service répond")
    public Map<String, String> hello() {
        return Map.of("message", "hello I'm stock-service");
    }

    @GetMapping("/pharmacy-events")
    @Operation(summary = "Consulter les événements pharmacie reçus via RabbitMQ")
    public List<PharmacyEvent> getReceivedPharmacyEvents() {
        return pharmacyEventListener.getReceivedEvents();
    }
}
