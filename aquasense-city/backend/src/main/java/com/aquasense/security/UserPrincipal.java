package com.aquasense.security;

import com.aquasense.domain.User;
import com.aquasense.domain.enums.Role;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.io.Serializable;
import java.time.Instant;
import java.util.Collection;
import java.util.List;

/**
 * The logged-in user as kept in the HTTP session. Holds only what the server needs to authorize
 * a request. The password hash is erased right after login (CredentialsContainer).
 * passwordVersion lets SessionRevalidationFilter end sessions that were created before a password change.
 */
public class UserPrincipal implements UserDetails, CredentialsContainer, Serializable {

    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String email;
    private String passwordHash;
    private final Role role;
    private final boolean enabled;
    private final Instant lockedUntil;
    private final long passwordVersion;

    public UserPrincipal(User user) {
        this.id = user.getId();
        this.email = user.getEmail();
        this.passwordHash = user.getPasswordHash();
        this.role = user.getRole();
        this.enabled = user.isEnabled();
        this.lockedUntil = user.getLockedUntil();
        this.passwordVersion = versionOf(user);
    }

    public static long versionOf(User user) {
        return user.getPasswordChangedAt() == null ? 0L : user.getPasswordChangedAt().toEpochMilli();
    }

    public Long getId() { return id; }
    public Role getRole() { return role; }
    public long getPasswordVersion() { return passwordVersion; }
    public boolean isAdmin() { return role == Role.ADMIN; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override public String getPassword() { return passwordHash; }
    @Override public String getUsername() { return email; }
    @Override public boolean isEnabled() { return enabled; }

    @Override
    public boolean isAccountNonLocked() {
        return lockedUntil == null || !lockedUntil.isAfter(Instant.now());
    }

    @Override
    public void eraseCredentials() {
        this.passwordHash = null;
    }
}
