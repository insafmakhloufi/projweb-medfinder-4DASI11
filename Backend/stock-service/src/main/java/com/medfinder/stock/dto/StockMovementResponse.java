package com.medfinder.stock.dto;

import com.medfinder.stock.entity.MovementType;
import com.medfinder.stock.entity.StockMovement;

import java.time.Instant;

/** Ce que l'API renvoie pour un mouvement de stock. */
public record StockMovementResponse(
        Long id,
        Long stockId,
        MovementType type,
        Integer quantity,
        String reference,
        Instant createdAt
) {

    public static StockMovementResponse from(StockMovement movement) {
        return new StockMovementResponse(
                movement.getId(),
                movement.getStock().getId(),
                movement.getType(),
                movement.getQuantity(),
                movement.getReference(),
                movement.getCreatedAt()
        );
    }
}
