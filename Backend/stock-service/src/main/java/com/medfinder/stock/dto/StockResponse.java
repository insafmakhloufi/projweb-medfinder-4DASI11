package com.medfinder.stock.dto;

import com.medfinder.stock.entity.Stock;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Ce que l'API renvoie pour une ligne de stock. */
public record StockResponse(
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
        LocalDateTime updatedAt
) {

    public static StockResponse from(Stock stock) {
        return new StockResponse(
                stock.getId(),
                stock.getPharmacyId(),
                stock.getMedicineId(),
                stock.getMedicineName(),
                stock.getQuantity(),
                stock.getPrice(),
                stock.getAlertThreshold(),
                stock.isAvailable(),
                stock.isLowStock(),
                stock.getCreatedAt(),
                stock.getUpdatedAt()
        );
    }
}
