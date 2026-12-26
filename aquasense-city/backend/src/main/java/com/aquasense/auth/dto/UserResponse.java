package com.aquasense.auth.dto;

import com.aquasense.domain.enums.Role;

/** What the browser learns about the logged-in user. Never contains the password or its hash. */
public record UserResponse(Long id, String email, String displayName, Role role) {
}
