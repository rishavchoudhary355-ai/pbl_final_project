package com.aquasense.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * There is deliberately NO role field: everybody who registers here is a CITIZEN.
 * Unknown JSON fields (for example "role") are ignored.
 */
public record RegisterRequest(
        @NotBlank @Size(min = 2, max = 80) @Pattern(regexp = "^[^<>]*$", message = "must not contain < or >")
        String displayName,
        @NotBlank @Size(max = 190) @Pattern(regexp = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$", message = "must be a valid email address")
        String email,
        @NotBlank @Size(max = 128) String password,
        Long preferredLocalityId) {
}
