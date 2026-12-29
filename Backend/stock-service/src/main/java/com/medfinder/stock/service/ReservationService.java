package com.medfinder.stock.service;

import com.medfinder.stock.dto.ReservationRequest;
import com.medfinder.stock.dto.ReservationResponse;
import com.medfinder.stock.entity.MovementType;
import com.medfinder.stock.entity.Stock;
import com.medfinder.stock.entity.StockMovement;
import com.medfinder.stock.exception.InsufficientStockException;
import com.medfinder.stock.exception.ReservationAlreadyExistsException;
import com.medfinder.stock.repository.ProcessedOperationRepository;
import com.medfinder.stock.repository.StockMovementRepository;
import com.medfinder.stock.repository.StockRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Réservation des quantités d'une commande, et compensation si elle est refusée ou annulée. */
@Service
public class ReservationService {

    private static final Logger log = LoggerFactory.getLogger(ReservationService.class);

    private final StockRepository stockRepository;
    private final StockMovementRepository movementRepository;
    private final ProcessedOperationRepository operationRepository;

    public ReservationService(StockRepository stockRepository, StockMovementRepository movementRepository,
                              ProcessedOperationRepository operationRepository) {
        this.stockRepository = stockRepository;
        this.movementRepository = movementRepository;
        this.operationRepository = operationRepository;
    }

    /** Tout ou rien : si une seule ligne manque de stock, la transaction est annulée (409). */
    @Transactional
    public ReservationResponse reserve(ReservationRequest request) {
        if (operationRepository.register("reservation:" + request.reference()) == 0) {
            throw new ReservationAlreadyExistsException(request.reference());
        }

        // regroupe les doublons ; l'ordre fixe évite les interblocages entre deux commandes
        Map<Long, Integer> quantities = new TreeMap<>();
        request.lines().forEach(line -> quantities.merge(line.medicineId(), line.quantity(), Integer::sum));

        List<ReservationResponse.Line> reserved = new ArrayList<>();
        quantities.forEach((medicineId, quantity) ->
                reserved.add(reserveLine(request, medicineId, quantity)));
        return new ReservationResponse(request.reference(), request.pharmacyId(), reserved);
    }

    private ReservationResponse.Line reserveLine(ReservationRequest request, Long medicineId, int quantity) {
        Stock stock = findStock(request.pharmacyId(), medicineId);
        if (stock == null) {
            throw new InsufficientStockException(request.pharmacyId(), medicineId, 0);
        }
        // UPDATE ... WHERE quantity >= :q : zéro ligne modifiée = stock insuffisant, jamais de survente
        if (stockRepository.decrementIfEnough(stock.getId(), quantity, LocalDateTime.now()) == 0) {
            Stock current = findStock(request.pharmacyId(), medicineId);
            throw new InsufficientStockException(request.pharmacyId(), medicineId,
                    current == null ? 0 : current.getQuantity());
        }
        movementRepository.save(new StockMovement(stockRepository.getReferenceById(stock.getId()),
                MovementType.ORDER, -quantity, request.reference()));
        return new ReservationResponse.Line(stock.getId(), medicineId, stock.getMedicineName(),
                quantity, stock.getPrice());
    }

    private Stock findStock(Long pharmacyId, Long medicineId) {
        return stockRepository.findByPharmacyIdAndMedicineId(pharmacyId, medicineId)
                .stream().findFirst().orElse(null);
    }

    /** Rend les quantités d'une commande. Sans effet si elle est inconnue ou déjà libérée. */
    @Transactional
    public void release(String reference) {
        List<StockMovement> orders =
                movementRepository.findByTypeAndReferenceOrderByStockIdAsc(MovementType.ORDER, reference);
        if (orders.isEmpty()) {
            log.warn("Aucune réservation pour la commande {} : message ignoré", reference);
            return;
        }
        if (operationRepository.register("release:" + reference) == 0) {
            log.info("Commande {} déjà libérée : message ignoré", reference);
            return;
        }
        // lu en une fois : increment() vide ensuite le contexte de persistance
        Map<Long, Integer> toRelease = new TreeMap<>();
        orders.forEach(order -> toRelease.merge(order.getStock().getId(), -order.getQuantity(), Integer::sum));

        toRelease.forEach((stockId, quantity) -> {
            stockRepository.increment(stockId, quantity, LocalDateTime.now());
            movementRepository.save(new StockMovement(stockRepository.getReferenceById(stockId),
                    MovementType.RELEASE, quantity, reference));
        });
    }
}
