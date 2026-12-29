package com.medfinder.medicine.exception;

/** Répond 409. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
