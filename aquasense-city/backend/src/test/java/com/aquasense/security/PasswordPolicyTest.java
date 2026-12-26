package com.aquasense.security;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordPolicyTest {

    private static List<String> check(String password) {
        return PasswordPolicy.validate(password, "asha.rao@example.com", "Asha Rao");
    }

    private static boolean mentions(List<String> problems, String text) {
        return problems.stream().anyMatch(p -> p.toLowerCase().contains(text));
    }

    @Test
    void strongPasswordIsAccepted() {
        assertTrue(check("Str0ngPassw0rd").isEmpty());
    }

    @Test
    void tooShortIsRejected() {
        assertTrue(mentions(check("Ab1"), "at least 10"));
    }

    @Test
    void missingCharacterTypesAreReported() {
        assertTrue(mentions(check("alllowercase123"), "uppercase"));
        assertTrue(mentions(check("ALLUPPERCASE123"), "lowercase"));
        assertTrue(mentions(check("NoDigitsInHereAtAll"), "digit"));
    }

    @Test
    void commonPasswordIsRejected() {
        assertTrue(mentions(PasswordPolicy.validate("Password123", "x@y.com", "Zed"), "common"));
    }

    @Test
    void passwordContainingEmailNameOrNameIsRejected() {
        assertTrue(mentions(check("Asha.raoRocks1"), "email"));
        assertTrue(mentions(PasswordPolicy.validate("MyAshaRao2026x", "q@y.com", "Asha Rao"), "name"));
        assertTrue(mentions(PasswordPolicy.validate("Welcome2Asha99", "q@y.com", "Asha Rao"), "name"));
        assertFalse(mentions(PasswordPolicy.validate("Str0ngPassw0rd", "q@y.com", "Test User"), "name"));
    }

    @Test
    void passwordLongerThan72BytesIsRejectedBecauseBcryptWouldIgnoreTheRest() {
        String tooLong = "Aa1" + "x".repeat(70);
        assertTrue(mentions(check(tooLong), "too long"));
        assertFalse(check("Aa1" + "x".repeat(60)).stream().anyMatch(p -> p.contains("too long")));
    }

    @Test
    void nullOrEmptyIsRejected() {
        assertEquals(1, check(null).size());
        assertEquals(1, check("").size());
    }
}
