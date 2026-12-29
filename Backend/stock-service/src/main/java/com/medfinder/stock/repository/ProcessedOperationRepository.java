package com.medfinder.stock.repository;

import com.medfinder.stock.entity.ProcessedOperation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProcessedOperationRepository extends JpaRepository<ProcessedOperation, String> {

    /** Renvoie 1 si l'opération est nouvelle, 0 si elle a déjà été traitée. */
    @Modifying
    @Query(value = """
            INSERT INTO processed_operations (operation_key, processed_at)
            VALUES (:key, CURRENT_TIMESTAMP)
            ON CONFLICT DO NOTHING
            """, nativeQuery = true)
    int register(@Param("key") String key);
}
