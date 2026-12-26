package com.aquasense.repository;

import com.aquasense.domain.MlModel;
import com.aquasense.domain.enums.MlModelType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MlModelRepository extends JpaRepository<MlModel, Long> {
    Optional<MlModel> findFirstByModelTypeAndActiveTrueOrderByTrainedAtDesc(MlModelType modelType);
}
