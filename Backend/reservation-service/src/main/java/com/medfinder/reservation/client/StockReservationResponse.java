package com.medfinder.reservation.client;

import java.math.BigDecimal;
import java.util.List;

/** Réponse de MS3 : quantités réservées, avec le prix de la pharmacie. */
public record StockReservationResponse(String reference, Long pharmacyId, List<Line> lines) {

    public record Line(Long stockId, Long medicineId, String medicineName, Integer quantity, BigDecimal unitPrice) {
    }
}
