package com.medfinder.reservation.client;

/** Ce que MS4 lit dans GET /api/v1/medicines/{id} (les autres clés sont ignorées). */
public record MedicineDto(Long id, String name) {
}
