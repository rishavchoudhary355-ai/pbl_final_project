package com.aquasense.auth;

import com.aquasense.common.ApiException;
import com.aquasense.domain.Locality;
import com.aquasense.domain.User;
import com.aquasense.domain.UserProfile;
import com.aquasense.domain.enums.Role;
import com.aquasense.repository.LocalityRepository;
import com.aquasense.repository.UserRepository;
import com.aquasense.security.PasswordPolicy;
import jakarta.persistence.EntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

/** The one place where user accounts are created, so every account follows the same rules. */
@Service
public class UserAccountService {

    private final UserRepository users;
    private final LocalityRepository localities;
    private final PasswordEncoder encoder;
    private final EntityManager em;

    public UserAccountService(UserRepository users, LocalityRepository localities,
                              PasswordEncoder encoder, EntityManager em) {
        this.users = users;
        this.localities = localities;
        this.encoder = encoder;
        this.em = em;
    }

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    @Transactional
    public User createUser(String rawEmail, String displayName, String rawPassword, Role role, Long preferredLocalityId) {
        String email = normalizeEmail(rawEmail);
        String name = displayName.trim();

        List<String> problems = PasswordPolicy.validate(rawPassword, email, name);
        if (!problems.isEmpty()) {
            throw ApiException.validation(problems);
        }
        if (users.existsByEmailIgnoreCase(email)) {
            throw emailTaken();
        }
        Locality locality = null;
        if (preferredLocalityId != null) {
            locality = localities.findById(preferredLocalityId).orElseThrow(() ->
                    ApiException.validation(List.of("preferredLocalityId: unknown locality")));
        }

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(encoder.encode(rawPassword));
        user.setRole(role);
        user.setPasswordChangedAt(Instant.now().truncatedTo(ChronoUnit.MILLIS));
        try {
            users.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            // two people registering the same email at the same moment: the unique key decides
            throw emailTaken();
        }

        UserProfile profile = new UserProfile();
        profile.setUserId(user.getId());
        profile.setDisplayName(name);
        profile.setPreferredLocality(locality);
        em.persist(profile);
        return user;
    }

    private static ApiException emailTaken() {
        return new ApiException(HttpStatus.CONFLICT, "EMAIL_ALREADY_REGISTERED",
                "An account with this email already exists. Try signing in instead.");
    }
}
