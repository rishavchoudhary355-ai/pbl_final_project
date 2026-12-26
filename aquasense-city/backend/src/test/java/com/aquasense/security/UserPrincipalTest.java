package com.aquasense.security;

import com.aquasense.domain.User;
import com.aquasense.domain.enums.Role;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserPrincipalTest {

    private static User user(Role role) {
        User u = new User();
        u.setEmail("a@example.com");
        u.setPasswordHash("$2a$04$hash");
        u.setRole(role);
        return u;
    }

    @Test
    void rolesBecomeSpringAuthorities() {
        assertEquals("ROLE_CITIZEN", new UserPrincipal(user(Role.CITIZEN)).getAuthorities().iterator().next().getAuthority());
        assertEquals("ROLE_ADMIN", new UserPrincipal(user(Role.ADMIN)).getAuthorities().iterator().next().getAuthority());
        assertTrue(new UserPrincipal(user(Role.ADMIN)).isAdmin());
        assertFalse(new UserPrincipal(user(Role.CITIZEN)).isAdmin());
    }

    @Test
    void passwordHashIsErasedAfterLogin() {
        UserPrincipal p = new UserPrincipal(user(Role.CITIZEN));
        assertEquals("$2a$04$hash", p.getPassword());
        p.eraseCredentials();
        assertNull(p.getPassword());
    }

    @Test
    void accountIsLockedOnlyWhileLockedUntilIsInTheFuture() {
        User u = user(Role.CITIZEN);
        assertTrue(new UserPrincipal(u).isAccountNonLocked());
        u.setLockedUntil(Instant.now().plus(Duration.ofMinutes(5)));
        assertFalse(new UserPrincipal(u).isAccountNonLocked());
        u.setLockedUntil(Instant.now().minus(Duration.ofMinutes(5)));
        assertTrue(new UserPrincipal(u).isAccountNonLocked());
    }

    @Test
    void passwordVersionChangesWhenThePasswordChangedAtChanges() {
        User u = user(Role.CITIZEN);
        long none = new UserPrincipal(u).getPasswordVersion();
        u.setPasswordChangedAt(Instant.parse("2026-11-29T10:00:00Z"));
        assertTrue(new UserPrincipal(u).getPasswordVersion() != none);
    }
}
