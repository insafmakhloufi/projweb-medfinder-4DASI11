package com.medfinder.reservation.event;

import com.medfinder.reservation.config.RabbitMQConfig;

import java.time.Instant;
import java.util.UUID;

/** Demande à MS3 de rendre les quantités réservées avec cette référence. */
public record StockReleasedEvent(String eventId, String eventType, String source, String reference, Instant occurredAt) {

    public static StockReleasedEvent of(String reference) {
        return new StockReleasedEvent(UUID.randomUUID().toString(), RabbitMQConfig.STOCK_RELEASED,
                "reservation-service", reference, Instant.now());
    }
}
