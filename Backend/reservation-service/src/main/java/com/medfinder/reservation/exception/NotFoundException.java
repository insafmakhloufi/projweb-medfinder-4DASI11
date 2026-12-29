package com.medfinder.reservation.exception;

/** Ressource inexistante, ici ou dans un autre microservice : 404. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
