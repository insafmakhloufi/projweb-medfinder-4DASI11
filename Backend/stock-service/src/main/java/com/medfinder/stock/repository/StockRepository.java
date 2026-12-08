package com.medfinder.stock.repository;

import com.medfinder.stock.entity.Stock;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockRepository extends JpaRepository<Stock, Long> {

    /** Disponibilité d'un médicament : toutes les pharmacies, du moins cher au plus cher. */
    List<Stock> findByMedicineIdOrderByPriceAsc(Long medicineId);

    /** Stock complet d'une pharmacie. */
    List<Stock> findByPharmacyIdOrderByMedicineIdAsc(Long pharmacyId);

    /** Ligne précise (pharmacie, médicament), s'il y en a une. */
    List<Stock> findByPharmacyIdAndMedicineId(Long pharmacyId, Long medicineId);

    boolean existsByPharmacyIdAndMedicineId(Long pharmacyId, Long medicineId);
}
