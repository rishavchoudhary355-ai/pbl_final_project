package com.aquasense.user;

import com.aquasense.common.ApiException;
import com.aquasense.security.UserPrincipal;
import com.aquasense.user.dto.ProfileResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Profile by id: allowed only for the owner or an administrator. Everyone else gets 403. */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final ProfileService profileService;

    public UserController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping("/{id}/profile")
    public ProfileResponse profile(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal me) {
        if (!me.isAdmin() && !me.getId().equals(id)) {
            throw ApiException.forbidden("You can only view your own profile.");
        }
        return profileService.getProfile(id);
    }
}
