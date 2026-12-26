package com.aquasense.auth;

import com.aquasense.domain.User;
import com.aquasense.domain.enums.Role;
import com.aquasense.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Creates the first administrator from configuration (ADMIN_EMAIL / ADMIN_PASSWORD in .env).
 * It never changes an existing account: promoting an existing user is a deliberate, manual SQL step
 * (see README). The public API cannot create administrators.
 */
@Service
public class AdminProvisioningService {

    public enum Outcome { CREATED, ALREADY_ADMIN, EXISTS_NOT_ADMIN }

    private final UserRepository users;
    private final UserAccountService accounts;

    public AdminProvisioningService(UserRepository users, UserAccountService accounts) {
        this.users = users;
        this.accounts = accounts;
    }

    @Transactional
    public Outcome ensureAdmin(String email, String password, String displayName) {
        Optional<User> existing = users.findByEmailIgnoreCase(UserAccountService.normalizeEmail(email));
        if (existing.isPresent()) {
            return existing.get().getRole() == Role.ADMIN ? Outcome.ALREADY_ADMIN : Outcome.EXISTS_NOT_ADMIN;
        }
        accounts.createUser(email, displayName, password, Role.ADMIN, null);
        return Outcome.CREATED;
    }
}
