package com.medfinder.stock.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

/** Corps de POST /api/v1/stocks : ajouter un médicament au stock d'une pharmacie. */
public record StockRequest(

        @NotNull(message = "pharmacyId est obligatoire")
        @Positive(message = "pharmacyId doit être positif")
        Long pharmacyId,

        @NotNull(message = "medicineId est obligatoire")
        @Positive(message = "medicineId doit être positif")
        Long medicineId,

        @NotNull(message = "quantity est obligatoire")
        @PositiveOrZero(message = "quantity doit être >= 0")
        Integer quantity,

        @NotNull(message = "price est obligatoire")
        @DecimalMin(value = "0.0", inclusive = false, message = "price doit être > 0")
        @Digits(integer = 7, fraction = 3, message = "price : 7 chiffres et 3 décimales au maximum")
        BigDecimal price,

        @NotNull(message = "alertThreshold est obligatoire")
        @PositiveOrZero(message = "alertThreshold doit être >= 0")
        Integer alertThreshold
) {
}
