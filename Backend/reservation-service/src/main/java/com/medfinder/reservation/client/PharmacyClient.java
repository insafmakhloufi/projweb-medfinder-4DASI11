package com.medfinder.reservation.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Appel synchrone vers MS1, par son nom Eureka. */
@FeignClient(name = "pharmacy-service", fallbackFactory = PharmacyClientFallbackFactory.class)
public interface PharmacyClient {

    @GetMapping("/api/v1/pharmacies/{id}")
    PharmacyDto findById(@PathVariable("id") Long id);
}
