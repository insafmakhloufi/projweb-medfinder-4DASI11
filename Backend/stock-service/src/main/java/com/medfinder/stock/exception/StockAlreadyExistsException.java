package com.medfinder.stock.exception;

/** Le couple (pharmacie, médicament) existe déjà : 409. */
public class StockAlreadyExistsException extends RuntimeException {

    public StockAlreadyExistsException(Long pharmacyId, Long medicineId) {
        super("Ce médicament (medicineId=" + medicineId + ") est déjà dans le stock de la pharmacie (pharmacyId="
                + pharmacyId + "). Utilisez PATCH pour modifier la quantité ou le prix.");
    }
}
