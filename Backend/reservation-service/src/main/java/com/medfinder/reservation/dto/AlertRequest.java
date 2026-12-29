package com.medfinder.reservation.dto;

import jakarta.validation.constraints.NotNull;

/** Corps de POST /api/v1/alerts. Sans pharmacyId, l'alerte vaut pour toutes les pharmacies. */
public record AlertRequest(

        @NotNull(message = "medicineId est obligatoire")
        Long medicineId,

        Long pharmacyId
) {
}
