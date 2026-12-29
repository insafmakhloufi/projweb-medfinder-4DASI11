package com.medfinder.pharmacy.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/pharmacies")
@Tag(name = "3. Diagnostics & Résilience", description = "Endpoints de test de santé et Circuit Breaker")
public class HelloController {

    @GetMapping("/helloPH")
    @Operation(summary = "Vérifier que pharmacy-service répond")
    public Map<String, String> hello() {
        return Map.of("message", "hello I'm pharmacy-service");
    }
}