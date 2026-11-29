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

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "service", "stock-service",
                        "status", "UNAVAILABLE",
                        "message", "Le service Stock est temporairement indisponible."
                ));
    }
}