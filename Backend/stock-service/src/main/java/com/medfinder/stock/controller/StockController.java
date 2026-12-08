package com.medfinder.stock.controller;

import com.medfinder.stock.dto.StockRequest;
import com.medfinder.stock.dto.StockResponse;
import com.medfinder.stock.dto.StockUpdateRequest;
import com.medfinder.stock.service.StockService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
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
 * GET    /api/v1/stocks?medicineId=&pharmacyId=   200
 * GET    /api/v1/stocks/{id}                      200, 404
 * POST   /api/v1/stocks                           201, 400, 409
 * PATCH  /api/v1/stocks/{id}                      200, 400, 404
 * DELETE /api/v1/stocks/{id}                      204, 404
 */
@RestController
@RequestMapping("/api/v1/stocks")
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    @GetMapping
    public List<StockResponse> findAll(@RequestParam(required = false) Long pharmacyId,
                                       @RequestParam(required = false) Long medicineId) {
        return stockService.findAll(pharmacyId, medicineId);
    }

    @GetMapping("/{id}")
    public StockResponse findById(@PathVariable Long id) {
        return stockService.findById(id);
    }

    @PostMapping
    public ResponseEntity<StockResponse> create(@Valid @RequestBody StockRequest request) {
        StockResponse created = stockService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PatchMapping("/{id}")
    public StockResponse update(@PathVariable Long id, @Valid @RequestBody StockUpdateRequest request) {
        return stockService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        stockService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
