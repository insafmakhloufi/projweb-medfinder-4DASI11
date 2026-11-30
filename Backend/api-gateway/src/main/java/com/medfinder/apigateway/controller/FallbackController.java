
package com.medfinder.apigateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class FallbackController {

    // Fallback pour Stock Service
    @RequestMapping("/fallback/stock")
    public ResponseEntity<Map<String, String>> stockFallback() {

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "service", "stock-service",
                        "status", "UNAVAILABLE",
                        "message", "Le service Stock est temporairement indisponible."
                ));
    }

    // Fallback pour Pharmacy Service
    @RequestMapping("/fallback/pharmacy")
    public ResponseEntity<Map<String, String>> pharmacyFallback() {

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "service", "pharmacy-service",
                        "status", "UNAVAILABLE",
                        "message", "Le service Pharmacy est temporairement indisponible."
                ));
    }

        // Fallback pour Medicine Service (MS2)
    @RequestMapping("/fallback/medicine")
    public ResponseEntity<Map<String, String>> medicineFallback() {

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "service", "medicine-service",
                        "status", "UNAVAILABLE",
                        "message", "Le service Medicaments est temporairement indisponible."
                ));
    }
}
