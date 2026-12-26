package com.aquasense.user.dto;

import com.aquasense.domain.enums.ReportCategory;
import com.aquasense.domain.enums.ReportStatus;
import com.aquasense.domain.enums.Severity;

import java.math.BigDecimal;
import java.time.Instant;

public record ReportResponse(
        String publicId, ReportCategory category, String description, Severity severity, ReportStatus status,
        String locationText, BigDecimal latitude, BigDecimal longitude,
        Instant createdAt, Instant updatedAt, Instant resolvedAt) {
}
