package com.medfinder.stock.controller;

import com.medfinder.stock.dto.StockMovementRequest;
import com.medfinder.stock.dto.StockMovementResponse;
import com.medfinder.stock.service.StockMovementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Mouvements de stock (MS3), réservés au pharmacien propriétaire.
 *
 * POST /api/v1/stocks/{id}/movements   réapprovisionner   201, 400, 401, 403, 404, 503
 * GET  /api/v1/stocks/{id}/movements   historique         200, 401, 403, 404, 503
 */
@RestController
@RequestMapping("/api/v1/stocks/{id}/movements")
@PreAuthorize("hasRole('PHARMACIST')")
@Tag(name = "Mouvements", description = "Réapprovisionnement et historique")
public class StockMovementController {

    private final StockMovementService movementService;

    public StockMovementController(StockMovementService movementService) {
        this.movementService = movementService;
    }

    @Operation(summary = "Réapprovisionner (publie stock.replenished)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StockMovementResponse restock(@PathVariable Long id, @Valid @RequestBody StockMovementRequest request,
                                         @AuthenticationPrincipal Jwt jwt) {
        return movementService.restock(id, request, jwt.getClaimAsString("preferred_username"));
    }

    @Operation(summary = "Historique, du plus récent au plus ancien")
    @GetMapping
    public List<StockMovementResponse> history(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return movementService.history(id, jwt.getClaimAsString("preferred_username"));
    }
}
