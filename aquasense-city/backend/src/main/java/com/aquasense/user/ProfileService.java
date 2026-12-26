package com.aquasense.user;

import com.aquasense.common.ApiException;
import com.aquasense.domain.Alert;
import com.aquasense.domain.CitizenReport;
import com.aquasense.domain.Locality;
import com.aquasense.domain.User;
import com.aquasense.domain.UserProfile;
import com.aquasense.domain.enums.AlertStatus;
import com.aquasense.domain.enums.Severity;
import com.aquasense.repository.AlertRepository;
import com.aquasense.repository.CitizenReportRepository;
import com.aquasense.repository.LocalityRepository;
import com.aquasense.repository.UserProfileRepository;
import com.aquasense.repository.UserRepository;
import com.aquasense.security.PasswordPolicy;
import com.aquasense.user.dto.AlertResponse;
import com.aquasense.user.dto.ChangePasswordRequest;
import com.aquasense.user.dto.LocalitySummary;
import com.aquasense.user.dto.ProfileResponse;
import com.aquasense.user.dto.ReportResponse;
import com.aquasense.user.dto.UpdateProfileRequest;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Everything a user can do with their OWN data. Every method takes the user id that comes from the
 * logged-in session (never from the request), so there is no way to ask for someone else's data here.
 */
@Service
public class ProfileService {

    private static final Set<AlertStatus> VISIBLE_ALERT_STATUSES = EnumSet.of(AlertStatus.ACTIVE, AlertStatus.ACKNOWLEDGED);

    private final UserRepository users;
    private final UserProfileRepository profiles;
    private final LocalityRepository localities;
    private final CitizenReportRepository reports;
    private final AlertRepository alerts;
    private final PasswordEncoder encoder;
    private final EntityManager em;

    public ProfileService(UserRepository users, UserProfileRepository profiles, LocalityRepository localities,
                          CitizenReportRepository reports, AlertRepository alerts,
                          PasswordEncoder encoder, EntityManager em) {
        this.users = users;
        this.profiles = profiles;
        this.localities = localities;
        this.reports = reports;
        this.alerts = alerts;
        this.encoder = encoder;
        this.em = em;
    }

    @Transactional
    public ProfileResponse getProfile(Long userId) {
        User user = loadUser(userId);
        return toResponse(user, profileOf(user));
    }

    @Transactional
    public String displayNameOf(Long userId) {
        return profileOf(loadUser(userId)).getDisplayName();
    }

    @Transactional
    public ProfileResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = loadUser(userId);
        UserProfile profile = profileOf(user);

        Locality locality = null;
        if (request.preferredLocalityId() != null) {
            locality = localities.findById(request.preferredLocalityId()).orElseThrow(() ->
                    ApiException.validation(List.of("preferredLocalityId: unknown locality")));
        }
        profile.setDisplayName(request.displayName().trim());
        String bio = request.bio() == null ? null : request.bio().trim();
        profile.setBio(bio == null || bio.isEmpty() ? null : bio);
        profile.setPreferredLocality(locality);
        if (request.alertEmailEnabled() != null) {
            profile.setAlertEmailEnabled(request.alertEmailEnabled());
        }
        if (request.alertMinSeverity() != null) {
            profile.setAlertMinSeverity(request.alertMinSeverity());
        }
        return toResponse(user, profile);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = loadUser(userId);
        if (!encoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CURRENT_PASSWORD_INCORRECT",
                    "Your current password is incorrect.");
        }
        List<String> problems = PasswordPolicy.validate(
                request.newPassword(), user.getEmail(), profileOf(user).getDisplayName());
        if (encoder.matches(request.newPassword(), user.getPasswordHash())) {
            problems.add("New password must be different from the current one.");
        }
        if (!problems.isEmpty()) {
            throw ApiException.validation(problems);
        }
        user.setPasswordHash(encoder.encode(request.newPassword()));
        user.setPasswordChangedAt(Instant.now().truncatedTo(ChronoUnit.MILLIS));
    }

    @Transactional(readOnly = true)
    public List<ReportResponse> myReports(Long userId) {
        return reports.findByUserIdOrderByCreatedAtDesc(userId).stream().map(ProfileService::toResponse).toList();
    }

    /**
     * "My alerts" = active alerts linked to one of my reports, plus alerts for my preferred locality
     * at or above my minimum severity. (There is no per-user alert inbox yet; read/unread comes later.)
     */
    @Transactional(readOnly = true)
    public List<AlertResponse> myAlerts(Long userId) {
        Map<Long, Alert> merged = new LinkedHashMap<>();
        alerts.findForUserReports(userId, VISIBLE_ALERT_STATUSES).forEach(a -> merged.put(a.getId(), a));

        UserProfile profile = profiles.findById(userId).orElse(null);
        if (profile != null && profile.getPreferredLocality() != null) {
            Set<Severity> severities = EnumSet.range(profile.getAlertMinSeverity(), Severity.SEVERE);
            alerts.findByLocalityIdAndSeverityInAndStatusInOrderByCreatedAtDesc(
                    profile.getPreferredLocality().getId(), severities, VISIBLE_ALERT_STATUSES)
                    .forEach(a -> merged.putIfAbsent(a.getId(), a));
        }
        return merged.values().stream()
                .sorted(Comparator.comparing(Alert::getCreatedAt).reversed())
                .map(ProfileService::toResponse).toList();
    }

    // ---------------- helpers ----------------

    private User loadUser(Long userId) {
        return users.findById(userId).orElseThrow(() -> ApiException.notFound("User not found."));
    }

    /** Accounts created directly in SQL may not have a profile row yet: create a basic one. */
    private UserProfile profileOf(User user) {
        return profiles.findById(user.getId()).orElseGet(() -> {
            UserProfile profile = new UserProfile();
            profile.setUserId(user.getId());
            String name = user.getEmail().split("@")[0];
            profile.setDisplayName(name.length() > 80 ? name.substring(0, 80) : name);
            em.persist(profile);
            return profile;
        });
    }

    private static ProfileResponse toResponse(User user, UserProfile profile) {
        Locality locality = profile.getPreferredLocality();
        LocalitySummary summary = locality == null ? null
                : new LocalitySummary(locality.getId(), locality.getCode(), locality.getName());
        return new ProfileResponse(user.getId(), user.getEmail(), profile.getDisplayName(), profile.getBio(), summary,
                profile.isAlertEmailEnabled(), profile.getAlertMinSeverity(), user.getRole(), user.getCreatedAt());
    }

    private static ReportResponse toResponse(CitizenReport r) {
        return new ReportResponse(r.getPublicId(), r.getCategory(), r.getDescription(), r.getSeverity(),
                r.getStatus(), r.getLocationText(), r.getLatitude(), r.getLongitude(),
                r.getCreatedAt(), r.getUpdatedAt(), r.getResolvedAt());
    }

    private static AlertResponse toResponse(Alert a) {
        return new AlertResponse(a.getPublicId(), a.getCategory(), a.getAlertKind(), a.getTitle(), a.getDescription(),
                a.getSeverity(), a.getStatus(), a.getAreaName(), a.getLatitude(), a.getLongitude(),
                a.getSourceLabel(), a.getStartsAt());
    }
}
