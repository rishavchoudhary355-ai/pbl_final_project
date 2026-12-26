package com.aquasense.auth;

import com.aquasense.common.ApiException;
import com.aquasense.domain.User;
import com.aquasense.domain.enums.Role;
import com.aquasense.repository.UserProfileRepository;
import com.aquasense.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Needs MySQL. Shows how the first administrator is created and that existing users are never promoted. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AdminProvisioningIT {

    @Autowired AdminProvisioningService provisioning;
    @Autowired UserAccountService accounts;
    @Autowired UserRepository users;
    @Autowired UserProfileRepository profiles;
    @Autowired PasswordEncoder encoder;

    private static String email() {
        return "admin-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
    }

    @Test
    void createsAnAdminWithABcryptHashAndIsIdempotent() {
        String email = email();
        assertEquals(AdminProvisioningService.Outcome.CREATED, provisioning.ensureAdmin(email, "Str0ngPassw0rd", "Administrator"));

        User admin = users.findByEmailIgnoreCase(email).orElseThrow();
        assertEquals(Role.ADMIN, admin.getRole());
        assertTrue(admin.getPasswordHash().startsWith("$2"));
        assertTrue(encoder.matches("Str0ngPassw0rd", admin.getPasswordHash()));
        assertTrue(profiles.findById(admin.getId()).isPresent());

        assertEquals(AdminProvisioningService.Outcome.ALREADY_ADMIN, provisioning.ensureAdmin(email, "Str0ngPassw0rd", "Administrator"));
    }

    @Test
    void neverPromotesAnExistingCitizen() {
        String email = email();
        accounts.createUser(email, "Normal Person", "Str0ngPassw0rd", Role.CITIZEN, null);

        assertEquals(AdminProvisioningService.Outcome.EXISTS_NOT_ADMIN, provisioning.ensureAdmin(email, "An0therStr0ngOne", "Administrator"));

        assertEquals(Role.CITIZEN, users.findByEmailIgnoreCase(email).orElseThrow().getRole());
    }

    @Test
    void weakAdminPasswordIsRefused() {
        String email = email();
        assertThrows(ApiException.class, () -> provisioning.ensureAdmin(email, "weak", "Administrator"));
    }
}
