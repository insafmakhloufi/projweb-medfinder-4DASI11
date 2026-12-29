package com.medfinder.stock.exception;

/** Le pharmacien connecté n'est pas rattaché à cette pharmacie : 403. */
public class NotPharmacyOwnerException extends RuntimeException {

    public NotPharmacyOwnerException(Long pharmacyId) {
        super("Vous n'êtes pas le pharmacien de la pharmacie " + pharmacyId + ".");
    }
}
