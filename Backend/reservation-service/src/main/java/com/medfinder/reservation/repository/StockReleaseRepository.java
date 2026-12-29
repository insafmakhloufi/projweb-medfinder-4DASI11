package com.medfinder.reservation.repository;

import com.medfinder.reservation.entity.StockRelease;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockReleaseRepository extends JpaRepository<StockRelease, String> {

    List<StockRelease> findTop100ByOrderByCreatedAtAsc();
}
