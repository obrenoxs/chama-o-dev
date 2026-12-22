package io.github.obrenoxs.chamaodev.github.dto;

public record GitHubRepositoryInfo(
        String fullName,
        boolean isPrivate,
        String defaultBranch,
        String templateFullName,
        boolean isTemplate) {
}