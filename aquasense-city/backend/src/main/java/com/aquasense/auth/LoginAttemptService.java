package com.aquasense.auth;

import com.aquasense.config.SecurityProperties;
import com.aquasense.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** Counts wrong passwords and locks the account temporarily after too many (brute-force protection). */
@Service
public class LoginAttemptService {

    private final UserRepository users;
    private final SecurityProperties props;

    public LoginAttemptService(UserRepository users, SecurityProperties props) {
        this.users = users;
        this.props = props;
    }

    @Transactional
    public void recordFailure(String email) {
        users.findByEmailIgnoreCase(email).ifPresent(user -> {
            int failures = user.getFailedLoginCount() + 1;
            if (failures >= props.maxFailedLogins()) {
                user.setLockedUntil(Instant.now().plus(props.lockDuration()));
                user.setFailedLoginCount(0);
            } else {
                user.setFailedLoginCount(failures);
            }
        });
    }

    @Transactional
    public void recordSuccess(Long userId) {
        users.findById(userId).ifPresent(user -> {
            user.setFailedLoginCount(0);
            user.setLockedUntil(null);
            user.setLastLoginAt(Instant.now());
        });
    }
}
