package com.medfinder.reservation.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Appel synchrone vers MS2, par son nom Eureka. */
@FeignClient(name = "medicine-service", fallbackFactory = MedicineClientFallbackFactory.class)
public interface MedicineClient {

    @GetMapping("/api/v1/medicines/{id}")
    MedicineDto findById(@PathVariable("id") Long id);
}
