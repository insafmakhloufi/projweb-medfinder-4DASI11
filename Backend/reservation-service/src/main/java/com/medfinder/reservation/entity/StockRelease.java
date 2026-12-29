package com.medfinder.reservation.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Quantités à rendre à MS3, enregistrées dans la même transaction que l'annulation (outbox).
 * La ligne est supprimée une fois stock.released publié : si RabbitMQ est arrêté, rien n'est perdu.
 */
@Entity
@Table(name = "stock_releases")
public class StockRelease {

    @Id
    @Column(length = 36)
    private String reference;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected StockRelease() {
    }

    public StockRelease(String reference) {
        this.reference = reference;
        this.createdAt = Instant.now();
    }

    public String getReference() {
        return reference;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
