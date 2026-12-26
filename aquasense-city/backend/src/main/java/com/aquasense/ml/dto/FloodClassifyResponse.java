package com.aquasense.ml.dto;

import java.util.List;

/** label is one of FLOODED_ROAD, WATERLOGGED_AREA, WET_ROAD, NORMAL_ROAD, UNCERTAIN. */
public record FloodClassifyResponse(
        String label,
        double confidence,
        String modelName,
        String modelVersion,
        List<String> limitations) {
}
