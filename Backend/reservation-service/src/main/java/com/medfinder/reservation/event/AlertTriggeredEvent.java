package com.medfinder.reservation.event;

import com.medfinder.reservation.config.RabbitMQConfig;
import com.medfinder.reservation.entity.StockAlert;

import java.time.Instant;
import java.util.UUID;

/** Le médicament attendu est revenu en stock (lu par MS5). */
public record AlertTriggeredEvent(
        String eventId,
        String eventType,
        String source,
        Long alertId,
        String patientUsername,
        Long medicineId,
        String medicineName,
        Long pharmacyId,
        Instant occurredAt
) implements DomainEvent {

    public static AlertTriggeredEvent of(StockAlert alert, Long pharmacyId) {
        return new AlertTriggeredEvent(UUID.randomUUID().toString(), RabbitMQConfig.ALERT_TRIGGERED,
                "reservation-service", alert.getId(), alert.getPatientUsername(), alert.getMedicineId(),
                alert.getMedicineName(), pharmacyId, Instant.now());
    }
}
