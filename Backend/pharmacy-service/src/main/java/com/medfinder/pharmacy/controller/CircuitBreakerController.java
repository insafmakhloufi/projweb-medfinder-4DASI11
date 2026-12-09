package com.medfinder.pharmacy.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/pharmacies")
@Tag(name = "3. Diagnostics & Résilience")
public class CircuitBreakerController {

    private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;

    public CircuitBreakerController(CircuitBreakerFactory<?, ?> circuitBreakerFactory) {
        this.circuitBreakerFactory = circuitBreakerFactory;
    }

    @GetMapping("/test-circuit-breaker")
    @Operation(summary = "Tester le Circuit Breaker Resilience4j")
    public Map<String, String> testCircuitBreaker(
            @Parameter(description = "Simuler un échec du service", example = "true")
            @RequestParam(defaultValue = "true") boolean fail) {

        return circuitBreakerFactory.create("pharmacyService").run(
            () -> {
                if (fail) {
                    throw new RuntimeException("Pharmacy service is unavailable!");
                }

                return Map.of("message", "Pharmacy service is working!");
            },
            exception -> Map.of(
                "message", "Fallback: Pharmacy service is temporarily unavailable!"
            )
        );
    }
}