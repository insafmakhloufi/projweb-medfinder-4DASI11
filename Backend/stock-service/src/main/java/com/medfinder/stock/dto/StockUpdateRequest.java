package com.medfinder.stock.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

/**
 * Corps de PATCH /api/v1/stocks/{id} : modification partielle.
 * Seuls les champs envoyés (non null) sont modifiés.
 * La pharmacie et le médicament ne changent pas : pour cela, supprimer puis recréer.
 */
public record StockUpdateRequest(

        @PositiveOrZero(message = "quantity doit être >= 0")
        Integer quantity,

        @DecimalMin(value = "0.0", inclusive = false, message = "price doit être > 0")
        @Digits(integer = 7, fraction = 3, message = "price : 7 chiffres et 3 décimales au maximum")
        BigDecimal price,

        @PositiveOrZero(message = "alertThreshold doit être >= 0")
        Integer alertThreshold
) {
}
