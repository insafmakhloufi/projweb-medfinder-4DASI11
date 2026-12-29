package com.medfinder.reservation.exception;

/** Règle métier non respectée (stock insuffisant, mauvais statut, doublon) : 409. */
public class ConflictException extends RuntimeException {

    private final String title;

    public ConflictException(String title, String message) {
        super(message);
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}
