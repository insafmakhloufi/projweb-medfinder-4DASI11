package com.medfinder.apigateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class FallbackController {

    @RequestMapping("/fallback/stock")
    public ResponseEntity<Map<String, String>> stockFallback() {
        return buildFallback("stock-service",
                "Le service Stock est temporairement indisponible.");
    }

    @RequestMapping("/fallback/reservation")
    public ResponseEntity<Map<String, String>> reservationFallback() {
        return buildFallback("reservation-service",
                "Le service Reservation est temporairement indisponible. Aucune reservation n'a ete enregistree.");
    }

    @RequestMapping("/fallback/notification")
    public ResponseEntity<Map<String, String>> notificationFallback() {
        return buildFallback("notification-service",
                "Le service Notification est temporairement indisponible.");
    }

    private ResponseEntity<Map<String, String>> buildFallback(String service, String message) {
        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "service", service,
                        "status", "UNAVAILABLE",
                        "message", message
                ));
    }
}