package com.medfinder.reservation.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/** Appel synchrone vers MS3 : route interne, non exposée par la Gateway. */
@FeignClient(name = "stock-service", fallbackFactory = StockClientFallbackFactory.class)
public interface StockClient {

    @PostMapping("/internal/v1/stocks/reservations")
    StockReservationResponse reserve(@RequestBody StockReservationRequest request);
}
