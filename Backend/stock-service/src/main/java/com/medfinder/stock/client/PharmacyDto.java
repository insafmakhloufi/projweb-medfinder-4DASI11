package com.medfinder.stock.client;

/** Ce que MS3 lit dans la réponse de GET /api/v1/pharmacies/{id} (les autres clés sont ignorées). */
public record PharmacyDto(Long id, String name, String address, String city, String phone,
                          String pharmacistUsername) {
}
