package com.medfinder.stock.controller;

import com.medfinder.stock.dto.ReservationRequest;
import com.medfinder.stock.dto.ReservationResponse;
import com.medfinder.stock.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Route interne, appelée par MS4 avec le jeton du patient. La Gateway ne l'expose pas.
 *
 * POST /internal/v1/stocks/reservations   201, 400, 401, 409
 */
@RestController
@RequestMapping("/internal/v1/stocks/reservations")
@Tag(name = "Interne", description = "Réservation des quantités par MS4")
public class InternalReservationController {

    private final ReservationService reservationService;

    public InternalReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @Operation(summary = "Réserver les quantités d'une commande (tout ou rien)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationResponse reserve(@Valid @RequestBody ReservationRequest request) {
        return reservationService.reserve(request);
    }
}
