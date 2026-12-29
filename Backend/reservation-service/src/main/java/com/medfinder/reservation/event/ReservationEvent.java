package com.medfinder.reservation.event;

import com.medfinder.reservation.entity.Order;
import com.medfinder.reservation.entity.OrderStatus;

import java.time.Instant;
import java.util.UUID;

/** reservation.created, .updated, .accepted, .refused, .ready, .picked_up, .cancelled, .expired (lus par MS5). */
public record ReservationEvent(
        String eventId,
        String eventType,
        String source,
        Long reservationId,
        String patientUsername,
        Long pharmacyId,
        String pharmacyName,
        OrderStatus status,
        Instant occurredAt
) implements DomainEvent {

    public static ReservationEvent of(String action, Order r) {
        return new ReservationEvent(UUID.randomUUID().toString(), "reservation." + action, "reservation-service",
                r.getId(), r.getPatientUsername(), r.getPharmacyId(), r.getPharmacyName(), r.getStatus(), Instant.now());
    }
}
