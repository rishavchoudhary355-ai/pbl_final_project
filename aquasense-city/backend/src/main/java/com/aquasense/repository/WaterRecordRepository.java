package com.aquasense.repository;

import com.aquasense.domain.WaterRecord;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WaterRecordRepository extends JpaRepository<WaterRecord, Long> {
    List<WaterRecord> findByLocalityIdAndRecordDateBetweenOrderByRecordDateAsc(
            Long localityId, LocalDate from, LocalDate to);
}
