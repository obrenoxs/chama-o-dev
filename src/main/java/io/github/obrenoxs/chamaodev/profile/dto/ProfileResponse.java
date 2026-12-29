package io.github.obrenoxs.chamaodev.profile.dto;

import java.util.List;

public record ProfileResponse(
        String username,
        String name,
        String avatarUrl,
        ProfileStatsResponse stats,
        List<ProfileTicketResponse> history
) {
}
