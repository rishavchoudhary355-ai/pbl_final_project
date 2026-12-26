package com.aquasense.repository;

import com.aquasense.domain.FloodRiskAssessment;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FloodRiskAssessmentRepository extends JpaRepository<FloodRiskAssessment, Long> {
    Optional<FloodRiskAssessment> findFirstByLocalityIdOrderByAssessedAtDesc(Long localityId);
}
