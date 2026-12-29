package com.medfinder.reservation.entity;

/** Cycle de vie d'une réservation. */
public enum OrderStatus {
    PENDING, ACCEPTED, REFUSED, READY, PICKED_UP, CANCELLED;

    public boolean canBecome(OrderStatus next) {
        return switch (this) {
            case PENDING -> next == ACCEPTED || next == REFUSED || next == CANCELLED;
            case ACCEPTED -> next == READY;
            // CANCELLED : réservation prête mais jamais retirée (expiration automatique)
            case READY -> next == PICKED_UP || next == CANCELLED;
            case REFUSED, PICKED_UP, CANCELLED -> false;
        };
    }
}
