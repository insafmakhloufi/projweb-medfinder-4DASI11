package com.medfinder.reservation.client;

/** Ce que MS4 lit dans GET /api/v1/pharmacies/{id} (les autres clés sont ignorées). */
public record PharmacyDto(Long id, String name, String pharmacistUsername, boolean active) {
}
