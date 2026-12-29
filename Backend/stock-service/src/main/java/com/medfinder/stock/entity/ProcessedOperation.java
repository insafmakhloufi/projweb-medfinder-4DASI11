package com.medfinder.stock.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Opérations déjà traitées : une réservation ou un message reçu deux fois n'a d'effet qu'une fois. */
@Entity
@Table(name = "processed_operations")
public class ProcessedOperation {

    @Id
    @Column(name = "operation_key", length = 150)
    private String operationKey;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt;

    protected ProcessedOperation() {
    }

    public String getOperationKey() {
        return operationKey;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }
}
