package com.medfinder.stock.exception;

/** Cette référence de commande a déjà servi à réserver : 409. */
public class ReservationAlreadyExistsException extends RuntimeException {

    public ReservationAlreadyExistsException(String reference) {
        super("Les quantités de la commande " + reference + " sont déjà réservées.");
    }
}
