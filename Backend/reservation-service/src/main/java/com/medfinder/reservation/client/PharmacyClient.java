package com.medfinder.reservation.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;

@FeignClient(name = "pharmacy-service", url = "${app.services.pharmacy-url:http://localhost:8081}")
public interface PharmacyClient {

    @GetMapping("/api/v1/pharmacies/helloPH")
    Map<String, Object> helloPharmacy();

    @GetMapping("/api/v1/pharmacies/{id}")
    Map<String, Object> getPharmacyById(@PathVariable("id") Long id);
}
