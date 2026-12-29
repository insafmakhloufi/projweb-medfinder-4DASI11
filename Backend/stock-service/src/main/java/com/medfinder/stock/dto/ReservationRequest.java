package com.medfinder.stock.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Corps de POST /internal/v1/stocks/reservations (envoyé par MS4).
 * reference : identifiant unique de la commande, choisi par MS4 ; il sert aussi à rendre les quantités.
 */
public record ReservationRequest(

        @NotBlank(message = "reference est obligatoire")
        @Size(max = 100, message = "reference : 100 caractères au maximum")
        String reference,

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
