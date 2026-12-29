package com.medfinder.stock.client;

/** Ce que MS3 lit dans la réponse de GET /api/v1/medicines/{id} (les autres clés sont ignorées). */
public record MedicineDto(Long id, String name) {
}
