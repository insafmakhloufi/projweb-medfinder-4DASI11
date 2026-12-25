package com.medfinder.stock.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Une ligne de stock avec le détail de sa pharmacie (GET /api/v1/stocks/{id}).
 * Mode dégradé : pharmacy vaut null si MS1 ne répond pas ou ne connaît pas la pharmacie.
 */
public record StockDetailResponse(
        Long id,
        Long pharmacyId,
        Long medicineId,
        String medicineName,
        Integer quantity,
        BigDecimal price,
        Integer alertThreshold,
        boolean available,
        boolean lowStock,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        PharmacySummary pharmacy
) {

    public static StockDetailResponse from(StockResponse s, PharmacySummary pharmacy) {
        return new StockDetailResponse(s.id(), s.pharmacyId(), s.medicineId(), s.medicineName(), s.quantity(),
                s.price(), s.alertThreshold(), s.available(), s.lowStock(), s.createdAt(), s.updatedAt(), pharmacy);
    }
}
