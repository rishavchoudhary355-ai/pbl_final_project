package com.aquasense.ml.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record DemandTrainResponse(
        String modelName,
        String modelVersion,
        Instant trainedAt,
        int trainingRows,
        int testRows,
        String trainingDataOrigin,
        List<ModelComparison> candidates,
        Map<String, Double> evaluationMetrics) {
}
