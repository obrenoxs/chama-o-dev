package io.github.obrenoxs.chamaodev.progress.dto;

import io.github.obrenoxs.chamaodev.ticket.enums.Difficulty;
import io.github.obrenoxs.chamaodev.ticket.enums.TicketType;

import java.util.List;
import java.util.Map;

public record CompletedSummaryResponse(
        long totalCompleted,
        Map<Difficulty, Long> byDifficulty,
        Map<TicketType, Long> byType,
        List<String> tags,
        List<CompletedTicketResponse> history
) {
}
