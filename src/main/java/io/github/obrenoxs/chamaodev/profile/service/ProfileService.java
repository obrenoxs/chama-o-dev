package io.github.obrenoxs.chamaodev.profile.service;

import io.github.obrenoxs.chamaodev.profile.dto.ProfileResponse;
import io.github.obrenoxs.chamaodev.profile.dto.ProfileStatsResponse;
import io.github.obrenoxs.chamaodev.profile.dto.ProfileTicketResponse;
import io.github.obrenoxs.chamaodev.progress.dto.CompletedSummaryResponse;
import io.github.obrenoxs.chamaodev.progress.service.ProgressService;
import io.github.obrenoxs.chamaodev.user.dto.UserSummaryResponse;
import io.github.obrenoxs.chamaodev.user.service.UserService;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ProfileService {

    private final UserService userService;
    private final ProgressService progressService;

    public ProfileService(UserService userService, ProgressService progressService) {
        this.userService = userService;
        this.progressService = progressService;
    }

    public ProfileResponse getProfile(String username) {
        UserSummaryResponse user = userService.findByUsername(username);
        CompletedSummaryResponse summary = progressService.getCompletedSummary(user.id());

        ProfileStatsResponse stats = new ProfileStatsResponse(
                summary.totalCompleted(),
                names(summary.byDifficulty()),
                names(summary.byType()),
                summary.tags());
        List<ProfileTicketResponse> history = summary.history().stream()
                .map(h -> new ProfileTicketResponse(
                        h.ticketId(), h.title(), String.valueOf(h.difficulty()), String.valueOf(h.type()), h.tags(),
                        h.startedAt(), h.completedAt(), h.durationSeconds(), h.solutionUrl(), h.ciStatus()))
                .toList();

        return new ProfileResponse(user.username(), user.name(), user.avatarUrl(), stats, history);
    }

    private static Map<String, Long> names(Map<?, Long> counts) {
        Map<String, Long> result = new LinkedHashMap<>();
        counts.forEach((key, total) -> result.put(String.valueOf(key), total));
        return result;
    }
}
