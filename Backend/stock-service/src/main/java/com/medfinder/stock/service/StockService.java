package com.medfinder.stock.service;

import com.medfinder.stock.client.MedicineClient;
import com.medfinder.stock.client.MedicineDto;
import com.medfinder.stock.dto.StockDetailResponse;
import com.medfinder.stock.dto.StockRequest;
import com.medfinder.stock.dto.StockResponse;
import com.medfinder.stock.dto.StockUpdateRequest;
import com.medfinder.stock.entity.MovementType;
import com.medfinder.stock.entity.Stock;
import com.medfinder.stock.entity.StockMovement;
import com.medfinder.stock.exception.StockAlreadyExistsException;
import com.medfinder.stock.exception.StockNotFoundException;
import com.medfinder.stock.repository.StockMovementRepository;
import com.medfinder.stock.repository.StockRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class StockService {

    private final StockRepository stockRepository;
    private final StockMovementRepository movementRepository;
    private final MedicineClient medicineClient;
    private final PharmacyAccessService pharmacyAccess;

    public StockService(StockRepository stockRepository, StockMovementRepository movementRepository,
                        MedicineClient medicineClient, PharmacyAccessService pharmacyAccess) {
        this.stockRepository = stockRepository;
        this.movementRepository = movementRepository;
        this.medicineClient = medicineClient;
        this.pharmacyAccess = pharmacyAccess;
    }

    /**
     * Liste filtrée :
     * - medicineId seul  : disponibilité d'un médicament dans toutes les pharmacies (prix croissant) ;
     * - pharmacyId seul  : stock d'une pharmacie ;
     * - les deux         : la ligne (pharmacie, médicament) ;
     * - aucun            : tout le stock.
     */
    public List<StockResponse> findAll(Long pharmacyId, Long medicineId) {
        List<Stock> stocks;
        if (pharmacyId != null && medicineId != null) {
            stocks = stockRepository.findByPharmacyIdAndMedicineId(pharmacyId, medicineId);
        } else if (medicineId != null) {
            stocks = stockRepository.findByMedicineIdOrderByPriceAsc(medicineId);
        } else if (pharmacyId != null) {
            stocks = stockRepository.findByPharmacyIdOrderByMedicineIdAsc(pharmacyId);
        } else {
            stocks = stockRepository.findAll();
        }
        return stocks.stream().map(StockResponse::from).toList();
    }

    /** Détail enrichi avec la pharmacie (MS1), ou sans elle si MS1 ne répond pas. */
    public StockDetailResponse findById(Long id) {
        StockResponse stock = StockResponse.from(getOrThrow(id));
        return StockDetailResponse.from(stock, pharmacyAccess.findSummaryOrNull(stock.pharmacyId()));
    }

    /** Pharmacien propriétaire (MS1), puis règle locale (409), puis médicament existant (MS2). */
    @Transactional
    public StockResponse create(StockRequest request, String username) {
        pharmacyAccess.checkOwner(request.pharmacyId(), username);
        if (stockRepository.existsByPharmacyIdAndMedicineId(request.pharmacyId(), request.medicineId())) {
            throw new StockAlreadyExistsException(request.pharmacyId(), request.medicineId());
        }
        MedicineDto medicine = medicineClient.findById(request.medicineId());

        Stock stock = new Stock(
                request.pharmacyId(),
                request.medicineId(),
                medicine.name(),
                request.quantity(),
                request.price(),
                request.alertThreshold()
        );
        stock = stockRepository.saveAndFlush(stock);
        movementRepository.save(new StockMovement(stock, MovementType.INITIAL, stock.getQuantity(), null));
        return StockResponse.from(stock);
    }

    @Transactional
    public StockResponse update(Long id, StockUpdateRequest request, String username) {
        checkOwner(id, username);
        Stock stock = getForUpdateOrThrow(id);
        if (request.quantity() != null && !request.quantity().equals(stock.getQuantity())) {
            int variation = request.quantity() - stock.getQuantity();
            movementRepository.save(new StockMovement(stock, MovementType.ADJUSTMENT, variation, null));
            stock.setQuantity(request.quantity());
        }
        if (request.price() != null) {
            stock.setPrice(request.price());
        }
        if (request.alertThreshold() != null) {
            stock.setAlertThreshold(request.alertThreshold());
        }
        return StockResponse.from(stockRepository.saveAndFlush(stock));
    }

    @Transactional
    public void delete(Long id, String username) {
        checkOwner(id, username);
        Stock stock = getForUpdateOrThrow(id);
        movementRepository.deleteByStockId(id);
        stockRepository.delete(stock);
    }

    /** Avant le verrou : la ligne n'est jamais bloquée pendant l'appel à MS1. */
    private void checkOwner(Long stockId, String username) {
        Long pharmacyId = stockRepository.findPharmacyIdById(stockId)
                .orElseThrow(() -> new StockNotFoundException(stockId));
        pharmacyAccess.checkOwner(pharmacyId, username);
    }

    private Stock getForUpdateOrThrow(Long id) {
        return stockRepository.findByIdForUpdate(id).orElseThrow(() -> new StockNotFoundException(id));
    }

    private Stock getOrThrow(Long id) {
        return stockRepository.findById(id).orElseThrow(() -> new StockNotFoundException(id));
    }
}
