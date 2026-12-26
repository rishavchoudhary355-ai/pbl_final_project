package com.aquasense.security;

import com.aquasense.domain.User;
import com.aquasense.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * On every /api request of a logged-in user, checks the database: is the account still there and
 * enabled, is the role unchanged, and has the password stayed the same since this session started?
 * If not, the session is destroyed and the request continues as anonymous (so the API answers 401).
 * This is what ends other sessions after a password change or when an admin disables an account.
 */
public class SessionRevalidationFilter extends OncePerRequestFilter {

    private final UserRepository users;

    public SessionRevalidationFilter(UserRepository users) {
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal principal
                && request.getRequestURI().startsWith("/api/")) {
            User current = users.findById(principal.getId()).orElse(null);
            boolean stale = current == null
                    || !current.isEnabled()
                    || current.getRole() != principal.getRole()
                    || UserPrincipal.versionOf(current) != principal.getPasswordVersion();
            if (stale) {
                SecurityContextHolder.clearContext();
                HttpSession session = request.getSession(false);
                if (session != null) {
                    session.invalidate();
                }
            }
        }
        chain.doFilter(request, response);
    }
}
