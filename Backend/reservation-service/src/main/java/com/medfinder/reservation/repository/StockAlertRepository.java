package com.medfinder.reservation.repository;

import com.medfinder.reservation.entity.AlertStatus;
import com.medfinder.reservation.entity.StockAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StockAlertRepository extends JpaRepository<StockAlert, Long> {

    List<StockAlert> findByPatientUsernameOrderByIdDesc(String patientUsername);

    List<StockAlert> findByPharmacyIdOrderByIdDesc(Long pharmacyId);

    Optional<StockAlert> findByIdAndPatientUsername(Long id, String patientUsername);

    /** Alertes à déclencher : pour cette pharmacie, ou pour n'importe laquelle. */
    @Query("select a from StockAlert a where a.status = :status and a.medicineId = :medicineId "
            + "and (a.pharmacyId is null or a.pharmacyId = :pharmacyId)")
    List<StockAlert> findToTrigger(@Param("status") AlertStatus status, @Param("medicineId") Long medicineId,
                                   @Param("pharmacyId") Long pharmacyId);
}
