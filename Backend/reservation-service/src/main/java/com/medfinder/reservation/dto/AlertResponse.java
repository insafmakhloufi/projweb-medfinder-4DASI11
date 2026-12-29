package com.medfinder.reservation.dto;

import com.medfinder.reservation.entity.AlertStatus;
import com.medfinder.reservation.entity.StockAlert;

import java.time.Instant;

public record AlertResponse(
        Long id,
        String patientUsername,
        Long medicineId,
        String medicineName,
        Long pharmacyId,
        AlertStatus status,
        Instant createdAt,
        Instant triggeredAt
) {

    public static AlertResponse from(StockAlert a) {
        return new AlertResponse(a.getId(), a.getPatientUsername(), a.getMedicineId(), a.getMedicineName(),
                a.getPharmacyId(), a.getStatus(), a.getCreatedAt(), a.getTriggeredAt());
    }
}
