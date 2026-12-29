package com.medfinder.pharmacy.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RefreshScope
@RequestMapping("/api/v1/pharmacies")
@Tag(name = "3. Diagnostics & Résilience", description = "Endpoints de test de santé et Circuit Breaker")
public class HelloController {

    @Value("${app.message:hello I'm pharmacy-service}")
    private String message;

    @Value("${spring.profiles.active:default}")
    private String activeProfile;

    @GetMapping("/helloPH")
    @Operation(summary = "Vérifier que pharmacy-service répond (avec message Config Server)")
    public Map<String, String> hello() {
        return Map.of(
                "message", message,
                "profile", activeProfile
        );
    }
}
