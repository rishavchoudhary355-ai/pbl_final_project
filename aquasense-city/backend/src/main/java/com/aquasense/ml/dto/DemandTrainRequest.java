package com.aquasense.ml.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/** trainingDataOrigin must be one of the data-origin labels (e.g. SYNTHETIC_DEMO, HISTORICAL). */
public record DemandTrainRequest(
        @NotEmpty @Valid List<DemandTrainingRecord> records,
        @NotBlank String trainingDataOrigin) {
}
