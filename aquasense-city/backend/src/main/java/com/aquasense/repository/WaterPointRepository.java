package com.aquasense.repository;

import com.aquasense.domain.WaterPoint;
import com.aquasense.domain.enums.WaterPointStatus;
import com.aquasense.domain.enums.WaterPointType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WaterPointRepository extends JpaRepository<WaterPoint, Long> {
    List<WaterPoint> findByLocalityIdOrderByNameAsc(Long localityId);

    List<WaterPoint> findByStatus(WaterPointStatus status);

    List<WaterPoint> findByPointType(WaterPointType pointType);

    List<WaterPoint> findByNameContainingIgnoreCase(String text);
}
