package com.medfinder.medicine.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/medicines")
@Tag(name = "Diagnostics", description = "Endpoint de test de santé de medicine-service")
public class HelloController {

    @Value("${server.port}")
    private String port;

    @GetMapping("/hello")
    @Operation(summary = "Vérifier que medicine-service répond")
    public Map<String, String> hello() {
        return Map.of(
                "message", "hello I'm medicine-service",
                "instance", port
        );
    }
}