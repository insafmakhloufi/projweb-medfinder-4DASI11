package com.medfinder.stock.repository;

import com.medfinder.stock.entity.MovementType;
import com.medfinder.stock.entity.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    /** Historique d'une ligne de stock, du plus récent au plus ancien. */
    List<StockMovement> findByStockIdOrderByIdDesc(Long stockId);

    /** Mouvements d'une commande. */
    List<StockMovement> findByTypeAndReferenceOrderByStockIdAsc(MovementType type, String reference);

    void deleteByStockId(Long stockId);
}
