package com.aquasense.security;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Password strength rules, shared by registration, password change and admin provisioning.
 * Returns friendly messages; an empty list means the password is acceptable.
 * The 72-byte limit exists because BCrypt silently ignores everything after 72 bytes.
 */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 10;
    public static final int MAX_BYTES = 72;

    private static final Set<String> COMMON = Set.of(
            "password", "password1", "password123", "passw0rd123", "1234567890", "123456789a", "qwertyuiop",
            "qwerty12345", "iloveyou123", "admin12345", "welcome123", "letmein1234", "aquasense", "aquasense123");

    private PasswordPolicy() { }

    public static List<String> validate(String password, String email, String displayName) {
        List<String> problems = new ArrayList<>();
        if (password == null || password.isEmpty()) {
            problems.add("Password is required.");
            return problems;
        }
        if (password.length() < MIN_LENGTH) {
            problems.add("Password must be at least " + MIN_LENGTH + " characters long.");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            problems.add("Password is too long (maximum " + MAX_BYTES + " bytes).");
        }
        if (password.chars().noneMatch(Character::isLowerCase)) {
            problems.add("Password must contain a lowercase letter.");
        }
        if (password.chars().noneMatch(Character::isUpperCase)) {
            problems.add("Password must contain an uppercase letter.");
        }
        if (password.chars().noneMatch(Character::isDigit)) {
            problems.add("Password must contain a digit.");
        }
        String lower = password.toLowerCase(Locale.ROOT);
        if (COMMON.contains(lower)) {
            problems.add("This password is too common. Choose something less guessable.");
        }
        if (email != null && !email.isBlank()) {
            String local = email.split("@")[0].toLowerCase(Locale.ROOT);
            if (local.length() >= 4 && lower.contains(local)) {
                problems.add("Password must not contain the first part of your email address.");
            }
        }
        if (displayName != null && containsNamePart(lower, displayName)) {
            problems.add("Password must not contain your name.");
        }
        return problems;
    }

    /** True if the password contains the whole name (spaces removed) or any name part of 4+ letters. */
    private static boolean containsNamePart(String lowerPassword, String displayName) {
        String name = displayName.trim().toLowerCase(Locale.ROOT);
        if (name.replace(" ", "").length() >= 4 && lowerPassword.contains(name.replace(" ", ""))) {
            return true;
        }
        for (String part : name.split("\\s+")) {
            if (part.length() >= 4 && lowerPassword.contains(part)) {
                return true;
            }
        }
        return false;
    }
}
