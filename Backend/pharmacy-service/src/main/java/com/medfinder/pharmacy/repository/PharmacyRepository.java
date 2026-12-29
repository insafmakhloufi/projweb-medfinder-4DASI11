package com.medfinder.pharmacy.repository;

import com.medfinder.pharmacy.entity.Pharmacy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PharmacyRepository extends JpaRepository<Pharmacy, Long> {

    List<Pharmacy> findByOnDutyTrue();

    List<Pharmacy> findByActiveTrue();

    List<Pharmacy> findByOnDutyTrueAndActiveTrue();

    List<Pharmacy> findByCityIgnoreCase(String city);

    List<Pharmacy> findByPharmacistUsername(String pharmacistUsername);

    @Query(value = """
            SELECT p.*
            FROM pharmacies p
            WHERE p.active = true
              AND (6371 * ACOS(
                    LEAST(1.0, GREATEST(-1.0,
                        COS(RADIANS(:lat)) * COS(RADIANS(p.latitude)) * COS(RADIANS(p.longitude) - RADIANS(:lng))
                        + SIN(RADIANS(:lat)) * SIN(RADIANS(p.latitude))
                    ))
                  )) <= :radiusKm
            ORDER BY (6371 * ACOS(
                    LEAST(1.0, GREATEST(-1.0,
                        COS(RADIANS(:lat)) * COS(RADIANS(p.latitude)) * COS(RADIANS(p.longitude) - RADIANS(:lng))
                        + SIN(RADIANS(:lat)) * SIN(RADIANS(p.latitude))
                    ))
                  )) ASC
            """, nativeQuery = true)
    List<Pharmacy> findNearbyPharmacies(
            @Param("lat") double lat,
            @Param("lng") double lng,
            @Param("radiusKm") double radiusKm);
}
