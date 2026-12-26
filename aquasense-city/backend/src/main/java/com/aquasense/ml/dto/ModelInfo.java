package com.aquasense.ml.dto;

import java.time.Instant;

/** Describes a model in the Python service. "available" is false until a model has really been trained. */
public record ModelInfo(boolean available, String modelName, String version, Instant trainedAt) {
}
