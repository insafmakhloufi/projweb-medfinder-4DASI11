package com.medfinder.reservation.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

/** Demande d'un patient : être prévenu du retour en stock d'un médicament. */
@Entity
@Table(name = "stock_alerts")
public class StockAlert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "patient_username", nullable = false, updatable = false, length = 100)
    private String patientUsername;

    @Column(name = "medicine_id", nullable = false, updatable = false)
    private Long medicineId;

    @Column(name = "medicine_name", nullable = false, updatable = false, length = 200)
    private String medicineName;

    /** null : n'importe quelle pharmacie. */
    @Column(name = "pharmacy_id", updatable = false)
    private Long pharmacyId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private AlertStatus status = AlertStatus.ACTIVE;

    /** Rempli seulement si l'alerte est ACTIVE : l'unicité interdit deux alertes actives identiques. */
    @Column(name = "active_key", unique = true, length = 150)
    private String activeKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "triggered_at")
    private Instant triggeredAt;

    @Version
    private Long version;

    protected StockAlert() {
    }

    public StockAlert(String patientUsername, Long medicineId, String medicineName, Long pharmacyId) {
        this.patientUsername = patientUsername;
        this.medicineId = medicineId;
        this.medicineName = medicineName;
        this.pharmacyId = pharmacyId;
        this.activeKey = patientUsername + ":" + medicineId + ":" + (pharmacyId == null ? "*" : pharmacyId);
    }

    public void trigger() {
        status = AlertStatus.TRIGGERED;
        activeKey = null;
        triggeredAt = Instant.now();
    }

    public void cancel() {
        status = AlertStatus.CANCELLED;
        activeKey = null;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getPatientUsername() {
        return patientUsername;
    }

    public Long getMedicineId() {
        return medicineId;
    }

    public String getMedicineName() {
        return medicineName;
    }

    public Long getPharmacyId() {
        return pharmacyId;
    }

    public AlertStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getTriggeredAt() {
        return triggeredAt;
    }
}
