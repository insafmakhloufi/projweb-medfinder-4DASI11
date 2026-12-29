package com.medfinder.stock.dto;

import com.medfinder.stock.entity.MovementType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Corps de POST /api/v1/stocks/{id}/movements. Seul le type RESTOCK est accepté. */
public record StockMovementRequest(

        @NotNull(message = "type est obligatoire")
        MovementType type,

        @NotNull(message = "quantity est obligatoire")
        @Positive(message = "quantity doit être > 0")
        Integer quantity,

        @Size(max = 100, message = "reference : 100 caractères au maximum")
        String reference
) {
}
