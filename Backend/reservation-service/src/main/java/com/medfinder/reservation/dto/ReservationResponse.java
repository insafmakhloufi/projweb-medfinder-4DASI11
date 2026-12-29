package com.medfinder.reservation.dto;

import com.medfinder.reservation.entity.Order;
import com.medfinder.reservation.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** pickupCode n'est visible que par le patient : il le donne à la pharmacie au moment du retrait. */
public record ReservationResponse(
        Long id,
        String patientUsername,
        Long pharmacyId,
        String pharmacyName,
        OrderStatus status,
        String pickupCode,
        BigDecimal totalAmount,
        List<Line> lines,
        Instant createdAt,
        Instant updatedAt
) {

    public record Line(Long medicineId, String medicineName, Integer quantity, BigDecimal unitPrice) {
    }

    public static ReservationResponse from(Order r) {
        return new ReservationResponse(r.getId(), r.getPatientUsername(), r.getPharmacyId(), r.getPharmacyName(),
                r.getStatus(), r.getPickupCode(), r.getTotalAmount(),
                r.getLines().stream().map(l -> new Line(l.getMedicineId(), l.getMedicineName(),
                        l.getQuantity(), l.getUnitPrice())).toList(),
                r.getCreatedAt(), r.getUpdatedAt());
    }

    public ReservationResponse withoutPickupCode() {
        return new ReservationResponse(id, patientUsername, pharmacyId, pharmacyName, status, null,
                totalAmount, lines, createdAt, updatedAt);
    }
}
