package com.aquasense.ml.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record DemandPredictRequest(
        @NotBlank @Size(max = 40) String localityCode,
        @NotNull LocalDate targetDate,
        @NotNull @Positive Integer populationEstimate,
        @DecimalMin("0") @DecimalMax("1000") Double rainfallMm,
        @DecimalMin("-10") @DecimalMax("55") Double temperatureC,
        @DecimalMin("0") Double previousDemandMl) {
}
