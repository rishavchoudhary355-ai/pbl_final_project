package com.aquasense.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/** Settings for talking to the Python ML service (see application.yml, prefix "aquasense.ml"). */
@Validated
@ConfigurationProperties(prefix = "aquasense.ml")
public record MlServiceProperties(
        @NotBlank String baseUrl,
        @NotBlank String apiKey,
        @NotNull Duration connectTimeout,
        @NotNull Duration readTimeout) {
}
