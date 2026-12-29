package com.medfinder.stock.dto;

import com.medfinder.stock.client.PharmacyDto;

/** Détail public d'une pharmacie, lu dans MS1. */
public record PharmacySummary(Long id, String name, String address, String city, String phone) {

    public static PharmacySummary from(PharmacyDto pharmacy) {
        return new PharmacySummary(pharmacy.id(), pharmacy.name(), pharmacy.address(),
                pharmacy.city(), pharmacy.phone());
    }
}
