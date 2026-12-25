package com.medfinder.stock.messaging;

import java.time.Instant;

/** Événement publié après un réapprovisionnement (format de l'annexe A.3 du rapport). */
public record StockReplenishedEvent(
        String eventId,
        String type,
        Long stockId,
        Long pharmacyId,
        Long medicineId,
        String medicineName,
        Integer quantity,
        Instant occurredAt
) {
}
