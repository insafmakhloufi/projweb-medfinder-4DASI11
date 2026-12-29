package com.medfinder.stock.client;

import com.medfinder.stock.exception.RemoteNotFoundException;
import com.medfinder.stock.exception.RemoteServiceException;
import feign.FeignException;
import feign.codec.DecodeException;
import org.springframework.http.HttpStatus;

/** Traduction des erreurs Feign : 404 introuvable, 502 réponse illisible, 503 service indisponible. */
final class RemoteErrors {

    private RemoteErrors() {
    }

    static RuntimeException translate(String service, String notFoundMessage, Throwable cause) {
        for (Throwable t = cause; t != null; t = t.getCause()) {
            if (t instanceof FeignException.NotFound) {
                return new RemoteNotFoundException(notFoundMessage);
            }
            if (t instanceof DecodeException) {
                return new RemoteServiceException(HttpStatus.BAD_GATEWAY,
                        "Réponse illisible de " + service, cause);
            }
        }
        return new RemoteServiceException(HttpStatus.SERVICE_UNAVAILABLE,
                service + " est indisponible, réessayez plus tard.", cause);
    }
}
