package com.medfinder.pharmacy.controller;

import org.springframework.web.bind.annotation.*;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/pharmacies")
public class CircuitBreakerController {

    private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;

    public CircuitBreakerController(CircuitBreakerFactory<?, ?> circuitBreakerFactory) {
        this.circuitBreakerFactory = circuitBreakerFactory;
    }

    @GetMapping("/test-circuit-breaker")
    public Map<String, String> testCircuitBreaker(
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