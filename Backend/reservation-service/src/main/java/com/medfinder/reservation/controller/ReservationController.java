package com.medfinder.reservation.controller;

import com.medfinder.reservation.config.CurrentUser;
import com.medfinder.reservation.dto.ReservationRequest;
import com.medfinder.reservation.dto.ReservationResponse;
import com.medfinder.reservation.dto.StatusUpdateRequest;
import com.medfinder.reservation.entity.OrderStatus;
import com.medfinder.reservation.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

/**
 * Réservations (MS4).
 *
 * POST   /api/v1/reservations               PATIENT                   201, 400, 401, 403, 404, 409, 503
 * GET    /api/v1/reservations?status=       PATIENT (les siennes)     200, 401
 * GET    /api/v1/reservations?pharmacyId=   PHARMACIST propriétaire   200, 401, 403, 503
 * GET    /api/v1/reservations/{id}          patient, pharmacien, ADMIN   200, 401, 403, 404
 * PUT    /api/v1/reservations/{id}          PATIENT, si PENDING       200, 400, 403, 404, 409, 503
 * DELETE /api/v1/reservations/{id}          PATIENT, si PENDING       204, 403, 404, 409
 * PATCH  /api/v1/reservations/{id}/status   PHARMACIST propriétaire   200, 400, 403, 404, 409, 503
 */
@RestController
@RequestMapping("/api/v1/reservations")
@Tag(name = "Réservations", description = "Réserver, suivre et retirer des médicaments")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @Operation(summary = "Réserver des médicaments (tout ou rien)")
    @ApiResponse(responseCode = "201", description = "Réservation créée")
    @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content)
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide", content = @Content)
    @ApiResponse(responseCode = "403", description = "Mauvais rôle, ou ressource d'un autre utilisateur", content = @Content)
    @ApiResponse(responseCode = "404", description = "Pharmacie ou médicament introuvable", content = @Content)
    @ApiResponse(responseCode = "409", description = "Stock insuffisant ou pharmacie inactive", content = @Content)
    @ApiResponse(responseCode = "503", description = "Service distant indisponible", content = @Content)
    @PreAuthorize("hasRole('PATIENT')")
    @PostMapping
    public ResponseEntity<ReservationResponse> create(@Valid @RequestBody ReservationRequest request,
                                                      JwtAuthenticationToken auth) {
        ReservationResponse created = reservationService.create(request, CurrentUser.from(auth));
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri()).body(created);
    }

    @Operation(summary = "Mes réservations (PATIENT), ou celles reçues par une pharmacie (PHARMACIST)")
    @ApiResponse(responseCode = "200", description = "Liste des réservations")
    @ApiResponse(responseCode = "400", description = "pharmacyId manquant pour un pharmacien", content = @Content)
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide", content = @Content)
    @ApiResponse(responseCode = "403", description = "Mauvais rôle, ou ressource d'un autre utilisateur", content = @Content)
    @ApiResponse(responseCode = "503", description = "Service distant indisponible", content = @Content)
    @PreAuthorize("hasAnyRole('PATIENT', 'PHARMACIST')")
    @GetMapping
    public List<ReservationResponse> findAll(@RequestParam(required = false) Long pharmacyId,
                                             @RequestParam(required = false) OrderStatus status,
                                             JwtAuthenticationToken auth) {
        return reservationService.findAll(pharmacyId, status, CurrentUser.from(auth));
    }

    @Operation(summary = "Détail d'une réservation")
    @ApiResponse(responseCode = "200", description = "Réservation trouvée")
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide", content = @Content)
    @ApiResponse(responseCode = "403", description = "Mauvais rôle, ou ressource d'un autre utilisateur", content = @Content)
    @ApiResponse(responseCode = "404", description = "Réservation introuvable", content = @Content)
    @ApiResponse(responseCode = "503", description = "Service distant indisponible", content = @Content)
    @GetMapping("/{id}")
    public ReservationResponse findById(@PathVariable Long id, JwtAuthenticationToken auth) {
        return reservationService.findById(id, CurrentUser.from(auth));
    }

    @Operation(summary = "Modifier les médicaments d'une réservation en attente")
    @ApiResponse(responseCode = "200", description = "Réservation modifiée")
    @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content)
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide", content = @Content)
    @ApiResponse(responseCode = "403", description = "Mauvais rôle, ou ressource d'un autre utilisateur", content = @Content)
    @ApiResponse(responseCode = "404", description = "Réservation introuvable", content = @Content)
    @ApiResponse(responseCode = "409", description = "Stock insuffisant, ou réservation déjà traitée", content = @Content)
    @ApiResponse(responseCode = "503", description = "Service distant indisponible", content = @Content)
    @PreAuthorize("hasRole('PATIENT')")
    @PutMapping("/{id}")
    public ReservationResponse update(@PathVariable Long id, @Valid @RequestBody ReservationRequest request,
                                      JwtAuthenticationToken auth) {
        return reservationService.update(id, request, CurrentUser.from(auth));
    }

    @Operation(summary = "Annuler une réservation en attente (les quantités sont rendues)")
    @ApiResponse(responseCode = "204", description = "Réservation annulée")
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide", content = @Content)
    @ApiResponse(responseCode = "403", description = "Mauvais rôle, ou ressource d'un autre utilisateur", content = @Content)
    @ApiResponse(responseCode = "404", description = "Réservation introuvable", content = @Content)
    @ApiResponse(responseCode = "409", description = "Statut incompatible", content = @Content)
    @PreAuthorize("hasRole('PATIENT')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable Long id, JwtAuthenticationToken auth) {
        reservationService.cancel(id, CurrentUser.from(auth));
    }

    @Operation(summary = "Accepter, refuser, marquer prête ou retirée")
    @ApiResponse(responseCode = "200", description = "Statut modifié")
    @ApiResponse(responseCode = "400", description = "Statut ou code de retrait incorrect", content = @Content)
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide", content = @Content)
    @ApiResponse(responseCode = "403", description = "Mauvais rôle, ou ressource d'un autre utilisateur", content = @Content)
    @ApiResponse(responseCode = "404", description = "Réservation introuvable", content = @Content)
    @ApiResponse(responseCode = "409", description = "Statut incompatible", content = @Content)
    @ApiResponse(responseCode = "503", description = "Service distant indisponible", content = @Content)
    @PreAuthorize("hasRole('PHARMACIST')")
    @PatchMapping("/{id}/status")
    public ReservationResponse changeStatus(@PathVariable Long id, @Valid @RequestBody StatusUpdateRequest request,
                                            JwtAuthenticationToken auth) {
        return reservationService.changeStatus(id, request, CurrentUser.from(auth));
    }
}
