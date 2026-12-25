package com.medfinder.stock.service;

import com.medfinder.stock.config.RabbitMQConfig;
import com.medfinder.stock.dto.StockMovementRequest;
import com.medfinder.stock.dto.StockMovementResponse;
import com.medfinder.stock.entity.MovementType;
import com.medfinder.stock.entity.Stock;
import com.medfinder.stock.entity.StockMovement;
import com.medfinder.stock.exception.InvalidMovementException;
import com.medfinder.stock.exception.StockNotFoundException;
import com.medfinder.stock.messaging.StockReplenishedEvent;
import com.medfinder.stock.repository.StockMovementRepository;
import com.medfinder.stock.repository.StockRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class StockMovementService {

    private final StockRepository stockRepository;
    private final StockMovementRepository movementRepository;
    private final PharmacyAccessService pharmacyAccess;
    private final ApplicationEventPublisher eventPublisher;

    public StockMovementService(StockRepository stockRepository, StockMovementRepository movementRepository,
                                PharmacyAccessService pharmacyAccess, ApplicationEventPublisher eventPublisher) {
        this.stockRepository = stockRepository;
        this.movementRepository = movementRepository;
        this.pharmacyAccess = pharmacyAccess;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Réapprovisionnement : la quantité et le mouvement sont enregistrés dans la même transaction.
     * La ligne est verrouillée pour que deux ajouts simultanés ne s'écrasent pas.
     * StockEventProducer publie ensuite stock.replenished, après le COMMIT.
     */
    @Transactional
    public StockMovementResponse restock(Long stockId, StockMovementRequest request, String username) {
        if (request.type() != MovementType.RESTOCK) {
            throw new InvalidMovementException("Seul le type RESTOCK est accepté ici (reçu : " + request.type()
                    + "). Les autres mouvements sont créés automatiquement.");
        }
        checkOwner(stockId, username);
        Stock stock = stockRepository.findByIdForUpdate(stockId)
                .orElseThrow(() -> new StockNotFoundException(stockId));

        long newQuantity = (long) stock.getQuantity() + request.quantity();
        if (newQuantity > Integer.MAX_VALUE) {
            throw new InvalidMovementException("La quantité totale dépasse le maximum autorisé.");
        }
        stock.setQuantity((int) newQuantity);

        StockMovement movement = movementRepository.save(
                new StockMovement(stock, MovementType.RESTOCK, request.quantity(), request.reference()));
        eventPublisher.publishEvent(new StockReplenishedEvent(UUID.randomUUID().toString(),
                RabbitMQConfig.STOCK_REPLENISHED, stock.getId(), stock.getPharmacyId(), stock.getMedicineId(),
                stock.getMedicineName(), request.quantity(), Instant.now()));
        return StockMovementResponse.from(movement);
    }

    /** Historique, du plus récent au plus ancien. */
    public List<StockMovementResponse> history(Long stockId, String username) {
        checkOwner(stockId, username);
        return movementRepository.findByStockIdOrderByIdDesc(stockId).stream()
                .map(StockMovementResponse::from)
                .toList();
    }

    private void checkOwner(Long stockId, String username) {
        Long pharmacyId = stockRepository.findPharmacyIdById(stockId)
                .orElseThrow(() -> new StockNotFoundException(stockId));
        pharmacyAccess.checkOwner(pharmacyId, username);
    }
}
