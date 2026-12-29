package com.medfinder.stock.exception;

/** La ressource demandée à un autre microservice n'existe pas : 404. */
public class RemoteNotFoundException extends RuntimeException {

    public RemoteNotFoundException(String message) {
        super(message);
    }
}
