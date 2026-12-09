package com.medfinder.pharmacy.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.time.LocalTime;

@Schema(description = "Requête de création ou mise à jour d'un horaire d'ouverture")
public record OpeningScheduleRequest(
        @Schema(description = "Jour de la semaine", example = "MONDAY",
                allowableValues = {"MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"})
        @NotBlank(message = "dayOfWeek is required")
        @Pattern(
                regexp = "(?i)^(MONDAY|TUESDAY|WEDNESDAY|THURSDAY|FRIDAY|SATURDAY|SUNDAY)$",
                message = "dayOfWeek must be one of MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY, SUNDAY"
        )
        String dayOfWeek,

        @Schema(description = "Heure d'ouverture (format HH:mm:ss)", type = "string", format = "time", example = "08:30:00")
        LocalTime openTime,

        @Schema(description = "Heure de fermeture (format HH:mm:ss)", type = "string", format = "time", example = "19:30:00")
        LocalTime closeTime,

        @Schema(description = "Indique si la pharmacie est fermée toute la journée", example = "false")
        boolean closedAllDay
) {
}
