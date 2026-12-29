package com.medfinder.pharmacy.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

@Schema(description = "Requête de création ou mise à jour complète d'une pharmacie")
public record PharmacyRequest(
        @Schema(description = "Nom de la pharmacie", example = "Pharmacie Centrale")
        @NotBlank(message = "name is required")
        @Size(max = 150, message = "name must not exceed 150 characters")
        String name,

        @Schema(description = "Adresse complète", example = "12 Avenue Habib Bourguiba")
        @NotBlank(message = "address is required")
        @Size(max = 255, message = "address must not exceed 255 characters")
        String address,

        @Schema(description = "Ville", example = "Tunis")
        @NotBlank(message = "city is required")
        @Size(max = 100, message = "city must not exceed 100 characters")
        String city,

        @Schema(description = "Numéro de téléphone (8 à 20 chiffres)", example = "71123456")
        @NotBlank(message = "phone is required")
        @Size(max = 30, message = "phone must not exceed 30 characters")
        @Pattern(
                regexp = "^\\+?[0-9\\s-]{8,20}$",
                message = "phone must contain 8 to 20 digits (optional leading +, spaces or dashes)"
        )
        String phone,

        @Schema(description = "Latitude GPS (-90 à 90)", example = "36.8008")
        @NotNull(message = "latitude is required")
        @DecimalMin(value = "-90.0", message = "latitude must be >= -90.0")
        @DecimalMax(value = "90.0", message = "latitude must be <= 90.0")
        Double latitude,

        @Schema(description = "Longitude GPS (-180 à 180)", example = "10.1815")
        @NotNull(message = "longitude is required")
        @DecimalMin(value = "-180.0", message = "longitude must be >= -180.0")
        @DecimalMax(value = "180.0", message = "longitude must be <= 180.0")
        Double longitude,

        @Schema(description = "Indique si la pharmacie est de garde", example = "true")
        boolean onDuty,

        @Schema(description = "Nom d'utilisateur du pharmacien propriétaire (commence par une lettre)", example = "ferdaous")
        @NotBlank(message = "pharmacistUsername is required")
        @Size(max = 100, message = "pharmacistUsername must not exceed 100 characters")
        @Pattern(
                regexp = "^[\\p{L}][\\p{L}\\p{N}\\s._-]*$",
                message = "pharmacistUsername must start with a letter"
        )
        String pharmacistUsername,

        @Schema(description = "Statut d'activation (validé par l'administrateur)", example = "true")
        Boolean active,

        @Schema(description = "Liste optionnelle des horaires d'ouverture par jour")
        @Valid
        List<OpeningScheduleRequest> openingSchedules
) {
}
