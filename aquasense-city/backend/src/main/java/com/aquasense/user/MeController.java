package com.aquasense.user;

import com.aquasense.auth.AuthService;
import com.aquasense.security.UserPrincipal;
import com.aquasense.user.dto.AlertResponse;
import com.aquasense.user.dto.ChangePasswordRequest;
import com.aquasense.user.dto.ProfileResponse;
import com.aquasense.user.dto.ReportResponse;
import com.aquasense.user.dto.UpdateProfileRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * "/api/me/..." always means the logged-in user. The id comes from the session, never from the URL
 * or the request body, so changing an id in a request cannot reveal anyone else's data.
 */
@RestController
@RequestMapping("/api/me")
public class MeController {

    private final ProfileService profileService;
    private final AuthService authService;

    public MeController(ProfileService profileService, AuthService authService) {
        this.profileService = profileService;
        this.authService = authService;
    }

    @GetMapping
    public ProfileResponse profile(@AuthenticationPrincipal UserPrincipal me) {
        return profileService.getProfile(me.getId());
    }

    @PutMapping("/profile")
    public ProfileResponse updateProfile(@AuthenticationPrincipal UserPrincipal me,
                                         @Valid @RequestBody UpdateProfileRequest request) {
        return profileService.updateProfile(me.getId(), request);
    }

    @PostMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@AuthenticationPrincipal UserPrincipal me,
                               @Valid @RequestBody ChangePasswordRequest request,
                               HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        profileService.changePassword(me.getId(), request);
        authService.refreshSession(httpRequest, httpResponse, me.getUsername());
    }

    @GetMapping("/reports")
    public List<ReportResponse> reports(@AuthenticationPrincipal UserPrincipal me) {
        return profileService.myReports(me.getId());
    }

    @GetMapping("/alerts")
    public List<AlertResponse> alerts(@AuthenticationPrincipal UserPrincipal me) {
        return profileService.myAlerts(me.getId());
    }
}
