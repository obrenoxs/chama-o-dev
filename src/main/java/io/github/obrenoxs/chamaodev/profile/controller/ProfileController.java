package io.github.obrenoxs.chamaodev.profile.controller;

import io.github.obrenoxs.chamaodev.shared.config.ApiErrors;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.github.obrenoxs.chamaodev.profile.dto.ProfileResponse;
import io.github.obrenoxs.chamaodev.profile.service.ProfileService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static io.github.obrenoxs.chamaodev.shared.config.ApiErrorCode.*;

@RestController
@RequestMapping("/api/profiles")
@Tag(name = "Perfil", description = "Perfil público e histórico de chamados concluídos.")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @ApiErrors({USER_NOT_FOUND})
    @GetMapping("/{username}")
    public ProfileResponse get(@PathVariable String username) {
        return profileService.getProfile(username);
    }
}
