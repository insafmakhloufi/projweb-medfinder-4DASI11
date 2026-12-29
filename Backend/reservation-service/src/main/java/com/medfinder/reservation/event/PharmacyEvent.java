package com.medfinder.reservation.event;

import java.time.Instant;

public record PharmacyEvent(
        String eventType,
        String source,
        Long pharmacyId,
        String pharmacyName,
        String city,
        boolean onDuty,
        boolean active,
        String pharmacistUsername,
        Instant occurredAt
) {
}
