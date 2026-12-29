package com.medfinder.pharmacy.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;

@FeignClient(name = "medicine-service", url = "${app.services.medicine-url:http://localhost:8082}")
public interface MedicineClient {

    @GetMapping("/api/v1/medicines/hello")
    Map<String, Object> hello();

    @GetMapping("/api/v1/medicines/{id}")
    Map<String, Object> getMedicineById(@PathVariable("id") Long id);
}
