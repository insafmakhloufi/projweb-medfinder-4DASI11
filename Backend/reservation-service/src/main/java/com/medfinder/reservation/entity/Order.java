package com.medfinder.reservation.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Commande (réservation) d'un patient dans une pharmacie. Pharmacie et médicaments sont référencés par identifiant. */
// Order est un mot réservé en SQL : table "orders", et nom "PharmacyOrder" dans les requêtes JPQL
@Entity(name = "PharmacyOrder")
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Référence envoyée à MS3 pour réserver, puis pour rendre les quantités. */
    @Column(name = "stock_reference", nullable = false, unique = true, length = 36)
    private String stockReference;

    @Column(name = "patient_username", nullable = false, updatable = false, length = 100)
    private String patientUsername;

    @Column(name = "pharmacy_id", nullable = false, updatable = false)
    private Long pharmacyId;

    /** Nom lu dans MS1 à la création ; null si MS1 ne répondait pas (mode dégradé). */
    @Column(name = "pharmacy_name", updatable = false, length = 150)
    private String pharmacyName;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private OrderStatus status = OrderStatus.PENDING;

    @Column(name = "pickup_code", nullable = false, updatable = false, unique = true, length = 20)
    private String pickupCode;

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 3)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** Verrou optimiste : deux changements simultanés ne s'écrasent pas. */
    @Version
    private Long version;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<OrderLine> lines = new ArrayList<>();

    protected Order() {
    }

    public Order(String patientUsername, Long pharmacyId, String pharmacyName, String pickupCode) {
        this.patientUsername = patientUsername;
        this.pharmacyId = pharmacyId;
        this.pharmacyName = pharmacyName;
        this.pickupCode = pickupCode;
    }

    /** Remplace les lignes par celles que MS3 vient de réserver et recalcule le total. */
    public void replaceLines(String stockReference, List<OrderLine> newLines) {
        this.stockReference = stockReference;
        lines.clear();
        totalAmount = BigDecimal.ZERO;
        for (OrderLine line : newLines) {
            line.setOrder(this);
            lines.add(line);
            totalAmount = totalAmount.add(line.getUnitPrice().multiply(BigDecimal.valueOf(line.getQuantity())));
        }
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getStockReference() {
        return stockReference;
    }

    public String getPatientUsername() {
        return patientUsername;
    }

    public Long getPharmacyId() {
        return pharmacyId;
    }

    public String getPharmacyName() {
        return pharmacyName;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public String getPickupCode() {
        return pickupCode;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public List<OrderLine> getLines() {
        return lines;
    }
}
