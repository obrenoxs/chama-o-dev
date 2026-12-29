package io.github.obrenoxs.chamaodev.authentication.service;

import io.github.obrenoxs.chamaodev.authentication.config.AppAdminProperties;
import io.github.obrenoxs.chamaodev.user.service.UserService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RoleResolver {

    public static final String MAINTAINER = "MAINTAINER";

    private final UserService userService;
    private final AppAdminProperties adminProperties;

    public RoleResolver(UserService userService, AppAdminProperties adminProperties) {
        this.userService = userService;
        this.adminProperties = adminProperties;
    }

    public List<String> rolesOf(Long userId) {
        Long githubId = userService.requireUser(userId).getGithubId();
        return adminProperties.isMaintainer(githubId) ? List.of(MAINTAINER) : List.of();
    }
}
