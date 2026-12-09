package com.medfinder.stock.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/stocks")
@Tag(name = "Diagnostics", description = "Endpoint de test de santé de stock-service")
public class HelloController {

    @GetMapping("/hello")
    @Operation(summary = "Vérifier que stock-service répond")
    public Map<String, String> hello() {
        return Map.of("message", "hello I'm stock-service");
    }
}
