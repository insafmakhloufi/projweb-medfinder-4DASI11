package com.medfinder.reservation.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medfinder.reservation.exception.ConflictException;
import com.medfinder.reservation.exception.NotFoundException;
import com.medfinder.reservation.exception.RemoteServiceException;
import feign.FeignException;
import feign.codec.DecodeException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Traduction des erreurs Feign : 404, 409 (avec le message de MS3), 502 réponse illisible, 503 panne. */
@Component
public class RemoteErrors {

    private final ObjectMapper objectMapper;

    public RemoteErrors(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public RuntimeException translate(String service, String notFoundMessage, Throwable cause) {
        for (Throwable t = cause; t != null; t = t.getCause()) {
            if (t instanceof FeignException.NotFound) {
                return new NotFoundException(notFoundMessage);
            }
            if (t instanceof FeignException.Conflict conflict) {
                return new ConflictException("Stock insuffisant", detail(conflict));
            }
            if (t instanceof DecodeException) {
                return new RemoteServiceException(HttpStatus.BAD_GATEWAY, "Réponse illisible de " + service, cause);
            }
        }
        return new RemoteServiceException(HttpStatus.SERVICE_UNAVAILABLE,
                service + " est indisponible, réessayez plus tard.", cause);
    }

    /** Champ detail du Problem Details renvoyé par MS3 : « Il reste 1 unité(s)... ». */
    private String detail(FeignException ex) {
        try {
            return objectMapper.readTree(ex.contentUTF8()).path("detail").asText("Stock insuffisant.");
        } catch (JsonProcessingException e) {
            return "Stock insuffisant.";
        }
    }
}
