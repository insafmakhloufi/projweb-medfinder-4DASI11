package com.medfinder.stock.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Stock d'un médicament dans une pharmacie.
 * pharmacyId (MS1) et medicineId (MS2) sont des références par identifiant :
 * pas de clé étrangère entre bases (database per service).
 * Le couple (pharmacie, médicament) est unique.
 */
@Entity
@Table(name = "stocks",
        uniqueConstraints = @UniqueConstraint(name = "uk_stock_pharmacy_medicine",
                columnNames = {"pharmacy_id", "medicine_id"}))
public class Stock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pharmacy_id", nullable = false)
    private Long pharmacyId;

    @Column(name = "medicine_id", nullable = false)
    private Long medicineId;

    /** Copie du nom lu dans MS2 à l'ajout, pour afficher le stock sans rappeler MS2. */
    @Column(name = "medicine_name", nullable = false, length = 200)
    private String medicineName;

    @Column(nullable = false)
    private Integer quantity;

    /** Prix de vente dans cette pharmacie (en dinars, 3 décimales). */
    @Column(nullable = false, precision = 10, scale = 3)
    private BigDecimal price;

    /** Seuil d'alerte : en dessous ou à ce niveau, le stock est considéré bas. */
    @Column(name = "alert_threshold", nullable = false)
    private Integer alertThreshold;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public Stock() {
    }

    public Stock(Long pharmacyId, Long medicineId, String medicineName, Integer quantity, BigDecimal price,
                 Integer alertThreshold) {
        this.pharmacyId = pharmacyId;
        this.medicineId = medicineId;
        this.medicineName = medicineName;
        this.quantity = quantity;
        this.price = price;
        this.alertThreshold = alertThreshold;
    }

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public boolean isAvailable() {
        return quantity != null && quantity > 0;
    }

    public boolean isLowStock() {
        return quantity != null && alertThreshold != null && quantity <= alertThreshold;
    }

    public Long getId() {
        return id;
    }

    public Long getPharmacyId() {
        return pharmacyId;
    }

    public void setPharmacyId(Long pharmacyId) {
        this.pharmacyId = pharmacyId;
    }

    public Long getMedicineId() {
        return medicineId;
    }

    public void setMedicineId(Long medicineId) {
        this.medicineId = medicineId;
    }

    public String getMedicineName() {
        return medicineName;
    }

    public void setMedicineName(String medicineName) {
        this.medicineName = medicineName;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Integer getAlertThreshold() {
        return alertThreshold;
    }

    public void setAlertThreshold(Integer alertThreshold) {
        this.alertThreshold = alertThreshold;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
