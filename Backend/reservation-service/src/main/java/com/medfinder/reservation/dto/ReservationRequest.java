package com.medfinder.reservation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Corps de POST /api/v1/reservations, et de PUT (pharmacyId y est ignoré : on ne change pas de pharmacie). */
public record ReservationRequest(

        @NotNull(message = "pharmacyId est obligatoire")
        Long pharmacyId,

        @NotEmpty(message = "lines ne doit pas être vide")
        @Size(max = 50, message = "50 lignes au maximum")
        List<@Valid @NotNull(message = "ligne vide") Line> lines
) {

    public record Line(

            @NotNull(message = "medicineId est obligatoire")
            Long medicineId,

            @NotNull(message = "quantity est obligatoire")
            @Positive(message = "quantity doit être > 0")
            @Max(value = 1000, message = "1000 unités au maximum par ligne")
            Integer quantity
    ) {
    }
}
