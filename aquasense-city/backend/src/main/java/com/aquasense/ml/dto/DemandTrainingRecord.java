package com.aquasense.ml.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record DemandTrainingRecord(
        @NotBlank @Size(max = 40) String localityCode,
        @NotNull LocalDate recordDate,
        @Positive Integer populationEstimate,
        @NotNull @DecimalMin("0") Double demandMl,
        @DecimalMin("0") Double supplyMl,
        @DecimalMin("0") Double rainfallMm,
        @DecimalMin("-10") @DecimalMax("55") Double temperatureC) {
}
