package com.medfinder.stock.controller;

import com.medfinder.stock.dto.StockDetailResponse;
import com.medfinder.stock.dto.StockRequest;
import com.medfinder.stock.dto.StockResponse;
import com.medfinder.stock.dto.StockUpdateRequest;
import com.medfinder.stock.service.StockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * CRUD du stock (MS3).
 *
 * GET    /api/v1/stocks?medicineId=    public                    200
 * GET    /api/v1/stocks?pharmacyId=    PHARMACIST                200, 401, 403
 * GET    /api/v1/stocks/{id}           public                    200, 404
 * POST   /api/v1/stocks                PHARMACIST propriétaire   201, 400, 401, 403, 404, 409, 503
 * PATCH  /api/v1/stocks/{id}           PHARMACIST propriétaire   200, 400, 401, 403, 404, 503
 * DELETE /api/v1/stocks/{id}           PHARMACIST propriétaire   204, 401, 403, 404, 503
 */
@RestController
@RequestMapping("/api/v1/stocks")
@Tag(name = "Stocks", description = "Disponibilité, prix et gestion du stock")
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    @Operation(summary = "Disponibilité d'un médicament (public) ou stock d'une pharmacie (PHARMACIST)")
    @ApiResponse(responseCode = "200", description = "Liste des lignes de stock")
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide", content = @Content)
    @ApiResponse(responseCode = "403", description = "Réservé au rôle PHARMACIST si medicineId est absent", content = @Content)
    @PreAuthorize("#medicineId != null or hasRole('PHARMACIST')")
    @GetMapping
    public List<StockResponse> findAll(@RequestParam(required = false) Long pharmacyId,
                                       @RequestParam(required = false) Long medicineId) {
        return stockService.findAll(pharmacyId, medicineId);
    }

    @Operation(summary = "Détail d'une ligne de stock, avec sa pharmacie")
    @ApiResponse(responseCode = "200", description = "Ligne trouvée")
    @ApiResponse(responseCode = "404", description = "Ligne de stock introuvable", content = @Content)
    @GetMapping("/{id}")
    public StockDetailResponse findById(@PathVariable Long id) {
        return stockService.findById(id);
    }

    @Operation(summary = "Ajouter un médicament au stock de sa pharmacie")
    @ApiResponse(responseCode = "201", description = "Ligne créée")
    @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content)
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide", content = @Content)
    @ApiResponse(responseCode = "403", description = "Mauvais rôle, ou pharmacie d'un autre pharmacien", content = @Content)
    @ApiResponse(responseCode = "404", description = "Pharmacie ou médicament introuvable", content = @Content)
    @ApiResponse(responseCode = "409", description = "Ce médicament est déjà dans le stock de la pharmacie", content = @Content)
    @ApiResponse(responseCode = "503", description = "Service distant indisponible", content = @Content)
    @PreAuthorize("hasRole('PHARMACIST')")
    @PostMapping
    public ResponseEntity<StockResponse> create(@Valid @RequestBody StockRequest request,
                                                @AuthenticationPrincipal Jwt jwt) {
        StockResponse created = stockService.create(request, jwt.getClaimAsString("preferred_username"));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Modifier la quantité, le prix ou le seuil")
    @ApiResponse(responseCode = "200", description = "Ligne modifiée")
    @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content)
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide", content = @Content)
    @ApiResponse(responseCode = "403", description = "Mauvais rôle, ou pharmacie d'un autre pharmacien", content = @Content)
    @ApiResponse(responseCode = "404", description = "Ligne de stock introuvable", content = @Content)
    @ApiResponse(responseCode = "503", description = "Service distant indisponible", content = @Content)
    @PreAuthorize("hasRole('PHARMACIST')")
    @PatchMapping("/{id}")
    public StockResponse update(@PathVariable Long id, @Valid @RequestBody StockUpdateRequest request,
                                @AuthenticationPrincipal Jwt jwt) {
        return stockService.update(id, request, jwt.getClaimAsString("preferred_username"));
    }

    @Operation(summary = "Supprimer une ligne de stock et son historique")
    @ApiResponse(responseCode = "204", description = "Ligne supprimée")
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide", content = @Content)
    @ApiResponse(responseCode = "403", description = "Mauvais rôle, ou pharmacie d'un autre pharmacien", content = @Content)
    @ApiResponse(responseCode = "404", description = "Ligne de stock introuvable", content = @Content)
    @ApiResponse(responseCode = "503", description = "Service distant indisponible", content = @Content)
    @PreAuthorize("hasRole('PHARMACIST')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        stockService.delete(id, jwt.getClaimAsString("preferred_username"));
        return ResponseEntity.noContent().build();
    }
}
