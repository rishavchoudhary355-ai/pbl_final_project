package com.aquasense.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Shows that passwords are stored as salted BCrypt hashes. Same encoder type as SecurityConfig (strength 4 only for speed). */
class PasswordHashingTest {

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);

    @Test
    void hashIsBcryptAndNeverContainsThePassword() {
        String hash = encoder.encode("Str0ngPassw0rd");
        assertTrue(hash.startsWith("$2"), "BCrypt hashes start with $2");
        assertEquals(60, hash.length());
        assertNotEquals("Str0ngPassw0rd", hash);
        assertFalse(hash.contains("Str0ngPassw0rd"));
    }

    @Test
    void samePasswordGivesDifferentHashesBecauseOfRandomSalt() {
        assertNotEquals(encoder.encode("Str0ngPassw0rd"), encoder.encode("Str0ngPassw0rd"));
    }

    @Test
    void rightPasswordMatchesAndWrongPasswordDoesNot() {
        String hash = encoder.encode("Str0ngPassw0rd");
        assertTrue(encoder.matches("Str0ngPassw0rd", hash));
        assertFalse(encoder.matches("Str0ngPassw0rd!", hash));
        assertFalse(encoder.matches("", hash));
    }
}
