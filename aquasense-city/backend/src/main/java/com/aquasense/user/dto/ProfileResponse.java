package com.aquasense.user.dto;

import com.aquasense.domain.enums.Role;
import com.aquasense.domain.enums.Severity;

import java.time.Instant;

public record ProfileResponse(
        Long id, String email, String displayName, String bio, LocalitySummary preferredLocality,
        boolean alertEmailEnabled, Severity alertMinSeverity, Role role, Instant createdAt) {
}
