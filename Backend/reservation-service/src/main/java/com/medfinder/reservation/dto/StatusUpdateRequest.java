package com.medfinder.reservation.dto;

import com.medfinder.reservation.entity.OrderStatus;
import jakarta.validation.constraints.NotNull;

/** Corps de PATCH /api/v1/reservations/{id}/status. pickupCode est demandé seulement pour PICKED_UP. */
public record StatusUpdateRequest(

        @NotNull(message = "status est obligatoire")
        OrderStatus status,

        String pickupCode
) {
}
