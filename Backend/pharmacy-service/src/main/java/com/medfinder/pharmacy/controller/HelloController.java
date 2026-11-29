package com.medfinder.pharmacy.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/pharmacies")
public class HelloController {

    @GetMapping("/helloPH")
    public Map<String, String> hello() {
        return Map.of("message", "hello I'm pharmacy-service");
    }
}