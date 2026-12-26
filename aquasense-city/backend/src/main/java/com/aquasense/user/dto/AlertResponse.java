package com.aquasense.user.dto;

import com.aquasense.domain.enums.AlertCategory;
import com.aquasense.domain.enums.AlertKind;
import com.aquasense.domain.enums.AlertStatus;
import com.aquasense.domain.enums.Severity;

import java.math.BigDecimal;
import java.time.Instant;

/** alertKind tells the UI whether this is OFFICIAL, SYSTEM_GENERATED, CITIZEN_REPORT or DEMO. */
public record AlertResponse(
        String publicId, AlertCategory category, AlertKind alertKind, String title, String description,
        Severity severity, AlertStatus status, String areaName, BigDecimal latitude, BigDecimal longitude,
        String sourceLabel, Instant startsAt) {
}
