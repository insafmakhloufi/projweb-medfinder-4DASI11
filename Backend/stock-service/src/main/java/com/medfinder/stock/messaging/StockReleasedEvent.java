package com.medfinder.stock.messaging;

import java.time.Instant;

/**
 * Événement publié par MS4 quand une commande est refusée ou annulée.
 * reference : la même que dans la demande de réservation.
 */
public record StockReleasedEvent(String eventId, String type, String reference, Instant occurredAt) {
}
