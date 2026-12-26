package com.aquasense.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/** Settings under "aquasense.security" in application.yml. */
@Validated
@ConfigurationProperties(prefix = "aquasense.security")
public record SecurityProperties(
        @DefaultValue("12") @Min(4) @Max(16) int bcryptStrength,
        @DefaultValue("5") @Min(1) int maxFailedLogins,
        @DefaultValue("15m") @NotNull Duration lockDuration,
        @DefaultValue("") String adminEmail,
        @DefaultValue("") String adminPassword) {
}
