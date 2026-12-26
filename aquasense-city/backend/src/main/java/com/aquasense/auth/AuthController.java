package com.aquasense.auth;

import com.aquasense.auth.dto.LoginRequest;
import com.aquasense.auth.dto.RegisterRequest;
import com.aquasense.auth.dto.UserResponse;
import com.aquasense.security.UserPrincipal;
import com.aquasense.user.ProfileService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * POST /api/auth/register   create a CITIZEN account
 * POST /api/auth/login      start a session (HttpOnly cookie)
 * POST /api/auth/logout     handled by Spring Security (see SecurityConfig)
 * GET  /api/auth/me         who am I? (401 when not signed in)
 * GET  /api/auth/csrf       makes sure the browser has an XSRF-TOKEN cookie
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final ProfileService profiles;

    public AuthController(AuthService authService, ProfileService profiles) {
        this.authService = authService;
        this.profiles = profiles;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public UserResponse login(@Valid @RequestBody LoginRequest request,
                              HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        return authService.login(request, httpRequest, httpResponse);
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal UserPrincipal me) {
        return new UserResponse(me.getId(), me.getUsername(), profiles.displayNameOf(me.getId()), me.getRole());
    }

    @GetMapping("/csrf")
    public ResponseEntity<Void> csrf() {
        return ResponseEntity.noContent().build();
    }
}
