package com.medfinder.pharmacy.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalTime;

@Schema(description = "Réponse représentant un horaire d'ouverture d'une pharmacie")
public record OpeningScheduleResponse(
        @Schema(description = "Identifiant unique de l'horaire", example = "1")
        Long id,

        @Schema(description = "Identifiant de la pharmacie associée", example = "1")
        Long pharmacyId,

        @Schema(description = "Jour de la semaine", example = "MONDAY")
        String dayOfWeek,

        @Schema(description = "Heure d'ouverture", type = "string", format = "time", example = "08:30:00")
        LocalTime openTime,

        @Schema(description = "Heure de fermeture", type = "string", format = "time", example = "19:30:00")
        LocalTime closeTime,

        @Schema(description = "Fermée toute la journée", example = "false")
        boolean closedAllDay
) {
}
