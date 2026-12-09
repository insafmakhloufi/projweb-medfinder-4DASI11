package com.medfinder.pharmacy.controller;

import com.medfinder.pharmacy.dto.OpeningScheduleRequest;
import com.medfinder.pharmacy.dto.OpeningScheduleResponse;
import com.medfinder.pharmacy.dto.PharmacyPatchRequest;
import com.medfinder.pharmacy.dto.PharmacyRequest;
import com.medfinder.pharmacy.dto.PharmacyResponse;
import com.medfinder.pharmacy.service.PharmacyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/pharmacies")
public class PharmacyController {

    private final PharmacyService pharmacyService;

    public PharmacyController(PharmacyService pharmacyService) {
        this.pharmacyService = pharmacyService;
    }

    @GetMapping
    @Tag(name = "1. Pharmacies", description = "CRUD et recherche des pharmacies (MS1)")
    @Operation(
            summary = "Lister ou filtrer les pharmacies",
            description = "Retourne toutes les pharmacies, ou filtre par garde (onDuty), statut actif, ville, "
                    + "ou proximité géographique (lat + lng + radiusKm optionnel, 10 km par défaut)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des pharmacies retournée"),
            @ApiResponse(responseCode = "400", description = "Paramètres géographiques invalides ou incomplets")
    })
    public ResponseEntity<List<PharmacyResponse>> getPharmacies(
            @Parameter(description = "Filtrer les pharmacies de garde", example = "true")
            @RequestParam(required = false) Boolean onDuty,
            @Parameter(description = "Filtrer les pharmacies actives", example = "true")
            @RequestParam(required = false) Boolean active,
            @Parameter(description = "Filtrer par ville (insensible à la casse)", example = "Tunis")
            @RequestParam(required = false) String city,
            @Parameter(description = "Latitude pour recherche de proximité", example = "36.8008")
            @RequestParam(required = false) Double lat,
            @Parameter(description = "Longitude pour recherche de proximité", example = "10.1815")
            @RequestParam(required = false) Double lng,
            @Parameter(description = "Rayon de recherche en km (défaut : 10)", example = "5")
            @RequestParam(required = false) Double radiusKm) {
        return ResponseEntity.ok(pharmacyService.getPharmacies(onDuty, active, city, lat, lng, radiusKm));
    }

    @GetMapping("/{id}")
    @Tag(name = "1. Pharmacies")
    @Operation(summary = "Récupérer une pharmacie par son ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pharmacie trouvée"),
            @ApiResponse(responseCode = "400", description = "ID invalide"),
            @ApiResponse(responseCode = "404", description = "Pharmacie introuvable")
    })
    public ResponseEntity<PharmacyResponse> getPharmacyById(
            @Parameter(description = "ID de la pharmacie", example = "1")
            @PathVariable Long id) {
        return ResponseEntity.ok(pharmacyService.getPharmacyById(id));
    }

    @PostMapping
    @Tag(name = "1. Pharmacies")
    @Operation(
            summary = "Créer une nouvelle pharmacie",
            description = "Crée une pharmacie et éventuellement sa liste d'horaires d'ouverture."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Pharmacie créée"),
            @ApiResponse(responseCode = "400", description = "Données invalides (contrôle de saisie)")
    })
    public ResponseEntity<PharmacyResponse> createPharmacy(@Valid @RequestBody PharmacyRequest request) {
        PharmacyResponse created = pharmacyService.createPharmacy(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @Tag(name = "1. Pharmacies")
    @Operation(summary = "Mettre à jour complètement une pharmacie")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pharmacie mise à jour"),
            @ApiResponse(responseCode = "400", description = "Données invalides"),
            @ApiResponse(responseCode = "404", description = "Pharmacie introuvable")
    })
    public ResponseEntity<PharmacyResponse> updatePharmacy(
            @Parameter(description = "ID de la pharmacie", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody PharmacyRequest request) {
        return ResponseEntity.ok(pharmacyService.updatePharmacy(id, request));
    }

    @PatchMapping("/{id}")
    @Tag(name = "1. Pharmacies")
    @Operation(
            summary = "Mettre à jour partiellement une pharmacie",
            description = "Permet par exemple de déclarer une garde (onDuty) ou d'activer/désactiver une pharmacie (active)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pharmacie mise à jour"),
            @ApiResponse(responseCode = "400", description = "Données invalides"),
            @ApiResponse(responseCode = "404", description = "Pharmacie introuvable")
    })
    public ResponseEntity<PharmacyResponse> patchPharmacy(
            @Parameter(description = "ID de la pharmacie", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody PharmacyPatchRequest request) {
        return ResponseEntity.ok(pharmacyService.patchPharmacy(id, request));
    }

    @DeleteMapping("/{id}")
    @Tag(name = "1. Pharmacies")
    @Operation(summary = "Supprimer une pharmacie")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Pharmacie supprimée"),
            @ApiResponse(responseCode = "404", description = "Pharmacie introuvable")
    })
    public ResponseEntity<Void> deletePharmacy(
            @Parameter(description = "ID de la pharmacie", example = "1")
            @PathVariable Long id) {
        pharmacyService.deletePharmacy(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/schedules")
    @Tag(name = "2. Horaires d'ouverture", description = "Gestion des horaires hebdomadaires d'une pharmacie")
    @Operation(summary = "Lister les horaires d'ouverture d'une pharmacie")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des horaires retournée"),
            @ApiResponse(responseCode = "404", description = "Pharmacie introuvable")
    })
    public ResponseEntity<List<OpeningScheduleResponse>> getSchedules(
            @Parameter(description = "ID de la pharmacie", example = "1")
            @PathVariable Long id) {
        return ResponseEntity.ok(pharmacyService.getSchedules(id));
    }

    @PostMapping("/{id}/schedules")
    @Tag(name = "2. Horaires d'ouverture")
    @Operation(summary = "Ajouter un horaire d'ouverture à une pharmacie")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Horaire créé"),
            @ApiResponse(responseCode = "400", description = "Horaire invalide ou jour déjà existant"),
            @ApiResponse(responseCode = "404", description = "Pharmacie introuvable")
    })
    public ResponseEntity<OpeningScheduleResponse> addSchedule(
            @Parameter(description = "ID de la pharmacie", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody OpeningScheduleRequest request) {
        OpeningScheduleResponse created = pharmacyService.addSchedule(id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}/schedules/{scheduleId}")
    @Tag(name = "2. Horaires d'ouverture")
    @Operation(summary = "Mettre à jour un horaire d'ouverture")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Horaire mis à jour"),
            @ApiResponse(responseCode = "400", description = "Horaire invalide ou jour déjà utilisé"),
            @ApiResponse(responseCode = "404", description = "Pharmacie ou horaire introuvable")
    })
    public ResponseEntity<OpeningScheduleResponse> updateSchedule(
            @Parameter(description = "ID de la pharmacie", example = "1")
            @PathVariable Long id,
            @Parameter(description = "ID de l'horaire", example = "1")
            @PathVariable Long scheduleId,
            @Valid @RequestBody OpeningScheduleRequest request) {
        return ResponseEntity.ok(pharmacyService.updateSchedule(id, scheduleId, request));
    }

    @DeleteMapping("/{id}/schedules/{scheduleId}")
    @Tag(name = "2. Horaires d'ouverture")
    @Operation(summary = "Supprimer un horaire d'ouverture")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Horaire supprimé"),
            @ApiResponse(responseCode = "404", description = "Pharmacie ou horaire introuvable")
    })
    public ResponseEntity<Void> deleteSchedule(
            @Parameter(description = "ID de la pharmacie", example = "1")
            @PathVariable Long id,
            @Parameter(description = "ID de l'horaire", example = "1")
            @PathVariable Long scheduleId) {
        pharmacyService.deleteSchedule(id, scheduleId);
        return ResponseEntity.noContent().build();
    }
}
