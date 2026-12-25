package com.medfinder.stock.repository;

import com.medfinder.stock.entity.Stock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface StockRepository extends JpaRepository<Stock, Long> {

    /** Disponibilité d'un médicament : toutes les pharmacies, du moins cher au plus cher. */
    List<Stock> findByMedicineIdOrderByPriceAsc(Long medicineId);

    /** Stock complet d'une pharmacie. */
    List<Stock> findByPharmacyIdOrderByMedicineIdAsc(Long pharmacyId);

    /** Ligne précise (pharmacie, médicament), s'il y en a une. */
    List<Stock> findByPharmacyIdAndMedicineId(Long pharmacyId, Long medicineId);

    /** Lecture avec verrou (SELECT ... FOR UPDATE) : à utiliser avant de changer la quantité. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Stock s where s.id = :id")
    Optional<Stock> findByIdForUpdate(@Param("id") Long id);

    /** Lit seulement la pharmacie, sans charger la ligne : la lecture avec verrou reste à jour ensuite. */
    @Query("select s.pharmacyId from Stock s where s.id = :id")
    Optional<Long> findPharmacyIdById(@Param("id") Long id);

    /** Décrément atomique : 1 si la quantité suffit, 0 sinon. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Stock s set s.quantity = s.quantity - :q, s.updatedAt = :now where s.id = :id and s.quantity >= :q")
    int decrementIfEnough(@Param("id") Long id, @Param("q") int quantity, @Param("now") LocalDateTime now);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Stock s set s.quantity = s.quantity + :q, s.updatedAt = :now where s.id = :id")
    int increment(@Param("id") Long id, @Param("q") int quantity, @Param("now") LocalDateTime now);

    boolean existsByPharmacyIdAndMedicineId(Long pharmacyId, Long medicineId);
}
