package io.github.obrenoxs.chamaodev.profile.controller;

import io.github.obrenoxs.chamaodev.profile.dto.ProfileResponse;
import io.github.obrenoxs.chamaodev.profile.service.ProfileService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profiles")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping("/{username}")
    public ProfileResponse get(@PathVariable String username) {
        return profileService.getProfile(username);
    }
}
