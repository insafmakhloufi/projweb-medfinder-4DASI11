package com.medfinder.reservation.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/reservations")
public class HelloController {

    @Value("${server.port}")
    private String port;

    @GetMapping("/hello")
    public Map<String, String> hello() {
        return Map.of(
                "message", "hello I'm reservation-service",
                "port", port
        );
    }
}