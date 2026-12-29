package io.github.obrenoxs.chamaodev.profile.dto;

import java.util.List;
import java.util.Map;

public record ProfileStatsResponse(
        long totalCompleted,
        Map<String, Long> byDifficulty,
        Map<String, Long> byType,
        List<String> tags
) {
}
