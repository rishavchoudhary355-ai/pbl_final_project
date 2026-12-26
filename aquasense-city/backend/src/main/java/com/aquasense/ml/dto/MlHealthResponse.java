package com.aquasense.ml.dto;

public record MlHealthResponse(String status, String service, String version,
                               ModelInfo demandModel, ModelInfo floodModel) {
}
