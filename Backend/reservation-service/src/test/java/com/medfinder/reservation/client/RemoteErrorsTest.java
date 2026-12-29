package com.medfinder.reservation.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medfinder.reservation.exception.ConflictException;
import com.medfinder.reservation.exception.NotFoundException;
import com.medfinder.reservation.exception.RemoteServiceException;
import feign.FeignException;
import feign.Request;
import feign.Response;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/** Traduction des erreurs Feign. */
class RemoteErrorsTest {

    private final RemoteErrors remoteErrors = new RemoteErrors(new ObjectMapper());
    private final Request request =
            Request.create(Request.HttpMethod.POST, "/", Map.of(), null, StandardCharsets.UTF_8, null);

    private FeignException error(int status, String body) {
        return FeignException.errorStatus("test", Response.builder().status(status).request(request)
                .headers(Map.of()).body(body, StandardCharsets.UTF_8).build());
    }

    @Test
    void conflictKeepsStockMessage() {
        RuntimeException ex = remoteErrors.translate("stock-service", "x", error(409, "{\"detail\": \"Il reste 1\"}"));
        assertInstanceOf(ConflictException.class, ex);
        assertEquals("Il reste 1", ex.getMessage());
    }

    @Test
    void notFoundAndUnavailable() {
        assertInstanceOf(NotFoundException.class, remoteErrors.translate("s", "x", error(404, "")));
        RuntimeException ex = remoteErrors.translate("s", "x", error(500, ""));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, assertInstanceOf(RemoteServiceException.class, ex).getStatus());
    }
}
