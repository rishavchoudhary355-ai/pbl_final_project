package com.aquasense.user.dto;

import com.aquasense.domain.enums.Severity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Only these fields can be changed by the user. Email, role and password have their own rules.
 * preferredLocalityId null = clear the preferred locality. The two alert settings are kept when null.
 */
public record UpdateProfileRequest(
        @NotBlank @Size(min = 2, max = 80) @Pattern(regexp = "^[^<>]*$", message = "must not contain < or >")
        String displayName,
        @Size(max = 240) @Pattern(regexp = "^[^<>]*$", message = "must not contain < or >")
        String bio,
        Long preferredLocalityId,
        Boolean alertEmailEnabled,
        Severity alertMinSeverity) {
}
