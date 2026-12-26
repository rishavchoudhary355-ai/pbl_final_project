package com.aquasense.ml.dto;

import java.time.Instant;
import java.util.Map;
import java.util.List;

/**
 * evaluationMetrics is only filled with numbers that were really calculated on a held-out test set
 * during training. It is null otherwise. Never invent accuracy figures.
 */
public record DemandPredictResponse(
        double predictedDemandMl,
        String modelName,
        String modelVersion,
        Instant predictedAt,
        String dataOrigin,
        Map<String, Double> featureImportances,
        Map<String, Double> evaluationMetrics,
        List<String> decisionInsights,
        String note,
        String trainingDataOrigin,
        Instant modelTrainedAt) {
}
