package com.medfinder.pharmacy.repository;

import com.medfinder.pharmacy.entity.OpeningSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OpeningScheduleRepository extends JpaRepository<OpeningSchedule, Long> {

    List<OpeningSchedule> findByPharmacyId(Long pharmacyId);

    Optional<OpeningSchedule> findByPharmacyIdAndDayOfWeekIgnoreCase(Long pharmacyId, String dayOfWeek);

    void deleteByPharmacyId(Long pharmacyId);
}
