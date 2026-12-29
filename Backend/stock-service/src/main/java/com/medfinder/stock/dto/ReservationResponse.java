package com.medfinder.stock.dto;

import java.math.BigDecimal;
import java.util.List;

/** Quantités réservées, avec le prix pratiqué par la pharmacie. */
public record ReservationResponse(String reference, Long pharmacyId, List<Line> lines) {

    public record Line(Long stockId, Long medicineId, String medicineName, Integer quantity, BigDecimal unitPrice) {
    }
}
