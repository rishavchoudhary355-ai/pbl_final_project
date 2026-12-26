package com.aquasense.repository;

import com.aquasense.domain.MlPrediction;
import com.aquasense.domain.enums.MlModelType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MlPredictionRepository extends JpaRepository<MlPrediction, Long> {
    List<MlPrediction> findTop20ByPredictionTypeOrderByCreatedAtDesc(MlModelType predictionType);
}
