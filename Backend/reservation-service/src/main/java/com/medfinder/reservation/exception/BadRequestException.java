package com.medfinder.reservation.exception;

/** Demande invalide : 400. */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
