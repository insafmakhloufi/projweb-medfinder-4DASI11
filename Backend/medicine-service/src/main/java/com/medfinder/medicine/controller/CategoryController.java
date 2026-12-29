package com.medfinder.medicine.controller;

import com.medfinder.medicine.dto.CategoryRequest;
import com.medfinder.medicine.dto.CategoryResponse;
import com.medfinder.medicine.service.CategoryService;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

/**
 * Catégories (MS2) : lecture publique, gestion par l'administrateur.
 *
 * GET    /api/v1/categories         public   200
 * GET    /api/v1/categories/{id}    public   200, 404
 * POST   /api/v1/categories         ADMIN    201, 400, 401, 403, 409
 * PUT    /api/v1/categories/{id}    ADMIN    200, 400, 401, 403, 404, 409
 * DELETE /api/v1/categories/{id}    ADMIN    204, 401, 403, 404, 409
 */
@RestController
@RequestMapping("/api/v1/categories")
@Tag(name = "Catégories", description = "Classement des médicaments")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @Operation(summary = "Lister les catégories")
    @GetMapping
    public List<CategoryResponse> findAll() {
        return categoryService.findAll();
    }

    @Operation(summary = "Détail d'une catégorie")
    @ApiResponse(responseCode = "200", description = "Catégorie trouvée")
    @ApiResponse(responseCode = "404", description = "Catégorie introuvable", content = @Content)
    @GetMapping("/{id}")
    public CategoryResponse findById(@PathVariable Long id) {
        return categoryService.findById(id);
    }

    @Operation(summary = "Ajouter une catégorie")
    @ApiResponse(responseCode = "201", description = "Créé")
    @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content)
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide", content = @Content)
    @ApiResponse(responseCode = "403", description = "Réservé au rôle ADMIN", content = @Content)
    @ApiResponse(responseCode = "409", description = "Cette catégorie existe déjà", content = @Content)
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<CategoryResponse> create(@Valid @RequestBody CategoryRequest request) {
        CategoryResponse created = categoryService.create(request);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri()).body(created);
    }

    @Operation(summary = "Modifier une catégorie")
    @ApiResponse(responseCode = "200", description = "Modifié")
    @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content)
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide", content = @Content)
    @ApiResponse(responseCode = "403", description = "Réservé au rôle ADMIN", content = @Content)
    @ApiResponse(responseCode = "404", description = "Catégorie introuvable", content = @Content)
    @ApiResponse(responseCode = "409", description = "Cette catégorie existe déjà", content = @Content)
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public CategoryResponse update(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        return categoryService.update(id, request);
    }

    @Operation(summary = "Supprimer une catégorie")
    @ApiResponse(responseCode = "204", description = "Supprimé")
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide", content = @Content)
    @ApiResponse(responseCode = "403", description = "Réservé au rôle ADMIN", content = @Content)
    @ApiResponse(responseCode = "404", description = "Catégorie introuvable", content = @Content)
    @ApiResponse(responseCode = "409", description = "La catégorie contient des médicaments", content = @Content)
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        categoryService.delete(id);
    }
}
