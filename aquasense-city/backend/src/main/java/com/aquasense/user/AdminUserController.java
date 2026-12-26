package com.aquasense.user;

import com.aquasense.common.ApiException;
import com.aquasense.domain.User;
import com.aquasense.domain.UserProfile;
import com.aquasense.repository.UserProfileRepository;
import com.aquasense.repository.UserRepository;
import com.aquasense.security.UserPrincipal;
import com.aquasense.user.dto.AdminUserResponse;
import com.aquasense.user.dto.SetEnabledRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Administrator-only user management. Protected twice: by the URL rule in SecurityConfig and by
 * @PreAuthorize here. There is deliberately no endpoint that changes anyone's role.
 */
@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final UserRepository users;
    private final UserProfileRepository profiles;

    public AdminUserController(UserRepository users, UserProfileRepository profiles) {
        this.users = users;
        this.profiles = profiles;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<AdminUserResponse> list(@RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "50") int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 200);
        List<User> found = users.findAll(PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt")))
                .getContent();
        Map<Long, UserProfile> profileById = profiles.findAllById(found.stream().map(User::getId).toList()).stream()
                .collect(Collectors.toMap(UserProfile::getUserId, Function.identity()));
        return found.stream().map(u -> toResponse(u, profileById.get(u.getId()))).toList();
    }

    @PatchMapping("/{id}/enabled")
    @Transactional
    public AdminUserResponse setEnabled(@PathVariable Long id, @Valid @RequestBody SetEnabledRequest request,
                                        @AuthenticationPrincipal UserPrincipal me) {
        User user = users.findById(id).orElseThrow(() -> ApiException.notFound("User not found."));
        if (user.getId().equals(me.getId()) && !request.enabled()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CANNOT_DISABLE_SELF", "You cannot disable your own account.");
        }
        user.setEnabled(request.enabled());
        return toResponse(user, profiles.findById(id).orElse(null));
    }

    private static AdminUserResponse toResponse(User u, UserProfile p) {
        boolean locked = u.getLockedUntil() != null && u.getLockedUntil().isAfter(Instant.now());
        return new AdminUserResponse(u.getId(), u.getEmail(), p == null ? null : p.getDisplayName(),
                u.getRole(), u.isEnabled(), locked, u.getCreatedAt(), u.getLastLoginAt());
    }
}
