package com.medfinder.pharmacy.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Réponse représentant une pharmacie et ses horaires d'ouverture")
public record PharmacyResponse(
        @Schema(description = "Identifiant unique de la pharmacie", example = "1")
        Long id,

        @Schema(description = "Nom de la pharmacie", example = "Pharmacie Centrale")
        String name,

        @Schema(description = "Adresse complète", example = "12 Avenue Habib Bourguiba")
        String address,

        @Schema(description = "Ville", example = "Tunis")
        String city,

        @Schema(description = "Téléphone", example = "71123456")
        String phone,

        @Schema(description = "Latitude GPS", example = "36.8008")
        double latitude,

        @Schema(description = "Longitude GPS", example = "10.1815")
        double longitude,

        @Schema(description = "Pharmacie de garde", example = "true")
        boolean onDuty,

        @Schema(description = "Nom d'utilisateur du pharmacien", example = "ferdaous")
        String pharmacistUsername,

        @Schema(description = "Pharmacie active / validée", example = "true")
        boolean active,

        @Schema(description = "Liste des horaires d'ouverture")
        List<OpeningScheduleResponse> openingSchedules
) {
}
