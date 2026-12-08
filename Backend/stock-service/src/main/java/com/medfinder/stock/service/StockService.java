package com.medfinder.stock.service;

import com.medfinder.stock.dto.StockRequest;
import com.medfinder.stock.dto.StockResponse;
import com.medfinder.stock.dto.StockUpdateRequest;
import com.medfinder.stock.entity.Stock;
import com.medfinder.stock.exception.StockAlreadyExistsException;
import com.medfinder.stock.exception.StockNotFoundException;
import com.medfinder.stock.repository.StockRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class StockService {

    private final StockRepository stockRepository;

    public StockService(StockRepository stockRepository) {
        this.stockRepository = stockRepository;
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

    public StockResponse findById(Long id) {
        return StockResponse.from(getOrThrow(id));
    }

    @Transactional
    public StockResponse create(StockRequest request) {
        if (stockRepository.existsByPharmacyIdAndMedicineId(request.pharmacyId(), request.medicineId())) {
            throw new StockAlreadyExistsException(request.pharmacyId(), request.medicineId());
        }
        Stock stock = new Stock(
                request.pharmacyId(),
                request.medicineId(),
                request.quantity(),
                request.price(),
                request.alertThreshold()
        );
        return StockResponse.from(stockRepository.saveAndFlush(stock));
    }

    @Transactional
    public StockResponse update(Long id, StockUpdateRequest request) {
        Stock stock = getOrThrow(id);
        if (request.quantity() != null) {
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
    public void delete(Long id) {
        Stock stock = getOrThrow(id);
        stockRepository.delete(stock);
    }

    private Stock getOrThrow(Long id) {
        return stockRepository.findById(id).orElseThrow(() -> new StockNotFoundException(id));
    }
}
