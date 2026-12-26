package com.aquasense.user.dto;

import com.aquasense.domain.enums.Role;

import java.time.Instant;

public record AdminUserResponse(
        Long id, String email, String displayName, Role role, boolean enabled, boolean locked,
        Instant createdAt, Instant lastLoginAt) {
}
