package com.medfinder.stock.controller;

import com.medfinder.stock.dto.StockMovementRequest;
import com.medfinder.stock.dto.StockMovementResponse;
import com.medfinder.stock.service.StockMovementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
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
    @ApiResponse(responseCode = "201", description = "Mouvement enregistré")
    @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content)
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide", content = @Content)
    @ApiResponse(responseCode = "403", description = "Mauvais rôle, ou pharmacie d'un autre pharmacien", content = @Content)
    @ApiResponse(responseCode = "404", description = "Ligne de stock introuvable", content = @Content)
    @ApiResponse(responseCode = "503", description = "Service distant indisponible", content = @Content)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StockMovementResponse restock(@PathVariable Long id, @Valid @RequestBody StockMovementRequest request,
                                         @AuthenticationPrincipal Jwt jwt) {
        return movementService.restock(id, request, jwt.getClaimAsString("preferred_username"));
    }

    @Operation(summary = "Historique, du plus récent au plus ancien")
    @ApiResponse(responseCode = "200", description = "Liste des mouvements")
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide", content = @Content)
    @ApiResponse(responseCode = "403", description = "Mauvais rôle, ou pharmacie d'un autre pharmacien", content = @Content)
    @ApiResponse(responseCode = "404", description = "Ligne de stock introuvable", content = @Content)
    @ApiResponse(responseCode = "503", description = "Service distant indisponible", content = @Content)
    @GetMapping
    public List<StockMovementResponse> history(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return movementService.history(id, jwt.getClaimAsString("preferred_username"));
    }
}
