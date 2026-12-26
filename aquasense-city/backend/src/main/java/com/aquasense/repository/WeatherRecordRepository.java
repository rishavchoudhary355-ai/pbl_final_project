package com.aquasense.repository;

import com.aquasense.domain.WeatherRecord;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WeatherRecordRepository extends JpaRepository<WeatherRecord, Long> {
    List<WeatherRecord> findByLocalityIdAndRecordDateBetweenOrderByRecordDateAsc(
            Long localityId, LocalDate from, LocalDate to);
}
