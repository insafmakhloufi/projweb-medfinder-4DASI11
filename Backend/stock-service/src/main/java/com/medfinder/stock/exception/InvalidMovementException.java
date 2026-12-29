package com.medfinder.stock.exception;

/** Mouvement refusé (type non autorisé, quantité trop grande) : 400. */
public class InvalidMovementException extends RuntimeException {

    public InvalidMovementException(String message) {
        super(message);
    }
}
