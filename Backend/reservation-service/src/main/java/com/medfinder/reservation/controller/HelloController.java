package com.medfinder.reservation.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/reservations")
@Tag(name = "Diagnostics", description = "Endpoint de test de santé de reservation-service")
public class HelloController {

    @Value("${server.port}")
    private String port;

    @GetMapping("/hello")
    @Operation(summary = "Vérifier que reservation-service répond")
    public Map<String, String> hello() {
        return Map.of(
                "message", "hello I'm reservation-service",
                "port", port
        );
    }
}