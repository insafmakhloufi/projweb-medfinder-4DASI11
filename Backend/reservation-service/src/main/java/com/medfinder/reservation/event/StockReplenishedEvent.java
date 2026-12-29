package com.medfinder.reservation.event;

/** Événement reçu de MS3 après un réapprovisionnement (les autres clés sont ignorées). */
public record StockReplenishedEvent(String eventId, Long stockId, Long pharmacyId, Long medicineId,
                                    String medicineName, Integer quantity) {
}
