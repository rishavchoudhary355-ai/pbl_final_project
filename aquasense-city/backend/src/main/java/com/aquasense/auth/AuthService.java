package com.aquasense.auth;

import com.aquasense.auth.dto.LoginRequest;
import com.aquasense.auth.dto.RegisterRequest;
import com.aquasense.auth.dto.UserResponse;
import com.aquasense.common.ApiException;
import com.aquasense.domain.User;
import com.aquasense.domain.enums.Role;
import com.aquasense.security.AppUserDetailsService;
import com.aquasense.security.UserPrincipal;
import com.aquasense.user.ProfileService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private static final String BAD_CREDENTIALS = "Invalid email or password.";

    private final UserAccountService accounts;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository contextRepository;
    private final LoginAttemptService attempts;
    private final AppUserDetailsService userDetailsService;
    private final ProfileService profiles;

    public AuthService(UserAccountService accounts, AuthenticationManager authenticationManager,
                       SecurityContextRepository contextRepository, LoginAttemptService attempts,
                       AppUserDetailsService userDetailsService, ProfileService profiles) {
        this.accounts = accounts;
        this.authenticationManager = authenticationManager;
        this.contextRepository = contextRepository;
        this.attempts = attempts;
        this.userDetailsService = userDetailsService;
        this.profiles = profiles;
    }

    /** Public registration. Always creates a CITIZEN. */
    public UserResponse register(RegisterRequest request) {
        User user = accounts.createUser(request.email(), request.displayName(), request.password(),
                Role.CITIZEN, request.preferredLocalityId());
        return new UserResponse(user.getId(), user.getEmail(), request.displayName().trim(), user.getRole());
    }

    /** Checks the password and, if correct, starts a server-side session. Wrong attempts are counted. */
    public UserResponse login(LoginRequest request, HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        String email = UserAccountService.normalizeEmail(request.email());
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(email, request.password()));
        } catch (LockedException e) {
            throw new ApiException(HttpStatus.LOCKED, "ACCOUNT_LOCKED",
                    "Too many failed sign-in attempts. Please wait a few minutes and try again.");
        } catch (DisabledException e) {
            // same answer as a wrong password, so disabled accounts cannot be discovered
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", BAD_CREDENTIALS);
        } catch (AuthenticationException e) {
            attempts.recordFailure(email);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", BAD_CREDENTIALS);
        }
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        attempts.recordSuccess(principal.getId());
        establishSession(httpRequest, httpResponse, authentication);
        return new UserResponse(principal.getId(), principal.getUsername(),
                profiles.displayNameOf(principal.getId()), principal.getRole());
    }

    /** After a password change: keep this browser logged in with fresh details; other sessions become invalid. */
    public void refreshSession(HttpServletRequest request, HttpServletResponse response, String email) {
        UserPrincipal fresh = (UserPrincipal) userDetailsService.loadUserByUsername(email);
        fresh.eraseCredentials();
        establishSession(request, response,
                UsernamePasswordAuthenticationToken.authenticated(fresh, null, fresh.getAuthorities()));
    }

    private void establishSession(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        if (request.getSession(false) != null) {
            request.changeSessionId();      // new session id after login (prevents session fixation)
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        contextRepository.saveContext(context, request, response);
    }
}
