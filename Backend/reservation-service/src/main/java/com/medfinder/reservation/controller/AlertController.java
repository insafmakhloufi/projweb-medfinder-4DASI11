package com.medfinder.reservation.controller;

import com.medfinder.reservation.config.CurrentUser;
import com.medfinder.reservation.dto.AlertRequest;
import com.medfinder.reservation.dto.AlertResponse;
import com.medfinder.reservation.service.AlertService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Alertes de retour en stock (MS4).
 *
 * POST   /api/v1/alerts               PATIENT                   201, 400, 401, 403, 404, 409, 503
 * GET    /api/v1/alerts               PATIENT (les siennes)     200, 401
 * GET    /api/v1/alerts?pharmacyId=   PHARMACIST propriétaire   200, 401, 403, 503
 * DELETE /api/v1/alerts/{id}          PATIENT                   204, 401, 404
 */
@RestController
@RequestMapping("/api/v1/alerts")
@Tag(name = "Alertes", description = "Être prévenu du retour en stock d'un médicament")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @Operation(summary = "Créer une alerte de retour en stock")
    @ApiResponse(responseCode = "201", description = "Alerte créée")
    @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content)
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide", content = @Content)
    @ApiResponse(responseCode = "403", description = "Mauvais rôle, ou ressource d'un autre utilisateur", content = @Content)
    @ApiResponse(responseCode = "404", description = "Pharmacie ou médicament introuvable", content = @Content)
    @ApiResponse(responseCode = "409", description = "Alerte déjà active ou pharmacie inactive", content = @Content)
    @ApiResponse(responseCode = "503", description = "Service distant indisponible", content = @Content)
    @PreAuthorize("hasRole('PATIENT')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AlertResponse create(@Valid @RequestBody AlertRequest request,
                                JwtAuthenticationToken auth) {
        return alertService.create(request, CurrentUser.from(auth));
    }

    @Operation(summary = "Mes alertes (PATIENT), ou celles d'une pharmacie (PHARMACIST)")
    @ApiResponse(responseCode = "200", description = "Liste des alertes")
    @ApiResponse(responseCode = "400", description = "pharmacyId manquant pour un pharmacien", content = @Content)
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide", content = @Content)
    @ApiResponse(responseCode = "403", description = "Mauvais rôle, ou ressource d'un autre utilisateur", content = @Content)
    @ApiResponse(responseCode = "503", description = "Service distant indisponible", content = @Content)
    @PreAuthorize("hasAnyRole('PATIENT', 'PHARMACIST')")
    @GetMapping
    public List<AlertResponse> findAll(@RequestParam(required = false) Long pharmacyId,
                                       JwtAuthenticationToken auth) {
        return alertService.findAll(pharmacyId, CurrentUser.from(auth));
    }

    @Operation(summary = "Annuler une alerte")
    @ApiResponse(responseCode = "204", description = "Alerte annulée")
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide", content = @Content)
    @ApiResponse(responseCode = "403", description = "Mauvais rôle, ou ressource d'un autre utilisateur", content = @Content)
    @ApiResponse(responseCode = "404", description = "Alerte introuvable", content = @Content)
    @PreAuthorize("hasRole('PATIENT')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable Long id, JwtAuthenticationToken auth) {
        alertService.cancel(id, CurrentUser.from(auth));
    }
}
