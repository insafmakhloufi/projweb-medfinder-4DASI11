package com.medfinder.reservation.client;

import java.util.List;

/** Corps de POST /internal/v1/stocks/reservations (contrat de MS3). */
public record StockReservationRequest(String reference, Long pharmacyId, List<Line> lines) {

    public record Line(Long medicineId, Integer quantity) {
    }
}
