package com.medfinder.stock.exception;

/** Quantité demandée supérieure à la quantité disponible : 409. */
public class InsufficientStockException extends RuntimeException {

    public InsufficientStockException(Long pharmacyId, Long medicineId, int left) {
        super("Il reste " + left + " unité(s) du médicament " + medicineId
                + " dans la pharmacie " + pharmacyId + ".");
    }
}
