package com.medfinder.reservation.repository;

import com.medfinder.reservation.entity.Order;
import com.medfinder.reservation.entity.OrderStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    /** Réservations d'un patient ; status null = toutes. */
    @EntityGraph(attributePaths = "lines")
    @Query("select r from PharmacyOrder r where r.patientUsername = :patient "
            + "and (:status is null or r.status = :status) order by r.id desc")
    List<Order> findForPatient(@Param("patient") String patient, @Param("status") OrderStatus status);

    /** Réservations reçues par une pharmacie ; status null = toutes. */
    @EntityGraph(attributePaths = "lines")
    @Query("select r from PharmacyOrder r where r.pharmacyId = :pharmacyId "
            + "and (:status is null or r.status = :status) order by r.id desc")
    List<Order> findForPharmacy(@Param("pharmacyId") Long pharmacyId, @Param("status") OrderStatus status);

    @Query("select r.id from PharmacyOrder r where r.status in :statuses and r.updatedAt < :limit")
    List<Long> findIdsNotUpdatedSince(@Param("statuses") Collection<OrderStatus> statuses,
                                      @Param("limit") Instant limit);
}
