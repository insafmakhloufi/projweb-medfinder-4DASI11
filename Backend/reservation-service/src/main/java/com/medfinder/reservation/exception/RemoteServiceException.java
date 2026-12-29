package com.medfinder.reservation.exception;

import org.springframework.http.HttpStatus;

/** Un autre microservice est indisponible (503) ou répond mal (502). */
public class RemoteServiceException extends RuntimeException {

    private final HttpStatus status;

    public RemoteServiceException(HttpStatus status, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
