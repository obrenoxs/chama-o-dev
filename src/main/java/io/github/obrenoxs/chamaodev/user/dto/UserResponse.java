package io.github.obrenoxs.chamaodev.user.dto;

public record UserResponse(
        Long githubId,
        String username,
        String avatarUrl,
        String name
) {}
