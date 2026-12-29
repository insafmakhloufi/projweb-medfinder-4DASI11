package com.medfinder.reservation.exception;

/** Utilisateur connecté mais non autorisé sur cette ressource : 403. */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
