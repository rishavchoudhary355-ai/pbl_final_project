package com.aquasense.repository;

import com.aquasense.domain.GeoBoundary;
import com.aquasense.domain.enums.BoundaryType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GeoBoundaryRepository extends JpaRepository<GeoBoundary, Long> {
    List<GeoBoundary> findByCityIdAndBoundaryType(Long cityId, BoundaryType boundaryType);
}
