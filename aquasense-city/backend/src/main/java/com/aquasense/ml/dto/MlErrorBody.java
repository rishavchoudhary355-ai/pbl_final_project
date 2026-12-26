package com.aquasense.ml.dto;

/** Error format returned by the Python service: {"code": "...", "message": "..."}. */
public record MlErrorBody(String code, String message) {
}
