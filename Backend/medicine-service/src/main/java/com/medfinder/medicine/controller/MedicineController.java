package com.medfinder.medicine.controller;

import com.medfinder.medicine.dto.MedicineRequest;
import com.medfinder.medicine.dto.MedicineResponse;
import com.medfinder.medicine.dto.PageResponse;
import com.medfinder.medicine.service.MedicineService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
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
 * Médicaments (MS2) : lecture publique, gestion par l'administrateur.
 *
 * GET    /api/v1/medicines?q=&categoryId=&page=&size=   public   200
 * GET    /api/v1/medicines/{id}                         public   200, 404 (appelé par MS3 et MS4)
 * GET    /api/v1/medicines/{id}/alternatives            public   200, 404
 * POST   /api/v1/medicines                              ADMIN    201, 400, 401, 403, 404, 409
 * PUT    /api/v1/medicines/{id}                         ADMIN    200, 400, 401, 403, 404, 409
 * DELETE /api/v1/medicines/{id}                         ADMIN    204, 401, 403, 404
 */
@RestController
@RequestMapping("/api/v1/medicines")
@Tag(name = "Médicaments", description = "Catalogue, recherche et génériques")
public class MedicineController {

    private final MedicineService medicineService;

    public MedicineController(MedicineService medicineService) {
        this.medicineService = medicineService;
    }

    @Operation(summary = "Rechercher par nom ou principe actif, avec filtre par catégorie")
    @GetMapping
    public PageResponse<MedicineResponse> search(@RequestParam(required = false) String q,
                                                 @RequestParam(required = false) Long categoryId,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        return medicineService.search(q, categoryId, page, size);
    }

    @Operation(summary = "Fiche d'un médicament")
    @ApiResponse(responseCode = "200", description = "Médicament trouvé")
    @ApiResponse(responseCode = "404", description = "Médicament introuvable", content = @Content)
    @GetMapping("/{id}")
    public MedicineResponse findById(@PathVariable Long id) {
        return medicineService.findById(id);
    }

    @Operation(summary = "Génériques : même principe actif, du moins cher au plus cher")
    @ApiResponse(responseCode = "200", description = "Liste des génériques")
    @ApiResponse(responseCode = "404", description = "Médicament introuvable", content = @Content)
    @GetMapping("/{id}/alternatives")
    public List<MedicineResponse> findAlternatives(@PathVariable Long id) {
        return medicineService.findAlternatives(id);
    }

    @Operation(summary = "Ajouter un médicament")
    @ApiResponse(responseCode = "201", description = "Créé")
    @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content)
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide", content = @Content)
    @ApiResponse(responseCode = "403", description = "Réservé au rôle ADMIN", content = @Content)
    @ApiResponse(responseCode = "404", description = "Catégorie introuvable", content = @Content)
    @ApiResponse(responseCode = "409", description = "Ce médicament existe déjà", content = @Content)
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<MedicineResponse> create(@Valid @RequestBody MedicineRequest request) {
        MedicineResponse created = medicineService.create(request);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri()).body(created);
    }

    @Operation(summary = "Modifier un médicament")
    @ApiResponse(responseCode = "200", description = "Modifié")
    @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content)
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide", content = @Content)
    @ApiResponse(responseCode = "403", description = "Réservé au rôle ADMIN", content = @Content)
    @ApiResponse(responseCode = "404", description = "Médicament ou catégorie introuvable", content = @Content)
    @ApiResponse(responseCode = "409", description = "Ce médicament existe déjà", content = @Content)
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public MedicineResponse update(@PathVariable Long id, @Valid @RequestBody MedicineRequest request) {
        return medicineService.update(id, request);
    }

    @Operation(summary = "Supprimer un médicament")
    @ApiResponse(responseCode = "204", description = "Supprimé")
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide", content = @Content)
    @ApiResponse(responseCode = "403", description = "Réservé au rôle ADMIN", content = @Content)
    @ApiResponse(responseCode = "404", description = "Médicament introuvable", content = @Content)
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        medicineService.delete(id);
    }
}
