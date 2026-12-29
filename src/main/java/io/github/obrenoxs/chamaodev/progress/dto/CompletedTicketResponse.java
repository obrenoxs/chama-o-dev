package io.github.obrenoxs.chamaodev.progress.dto;

import io.github.obrenoxs.chamaodev.progress.enums.CiStatus;
import io.github.obrenoxs.chamaodev.ticket.enums.Difficulty;
import io.github.obrenoxs.chamaodev.ticket.enums.TicketType;

import java.time.Instant;
import java.util.List;

public record CompletedTicketResponse(
        Long ticketId,
        String title,
        Difficulty difficulty,
        TicketType type,
        List<String> tags,
        Instant startedAt,
        Instant completedAt,
        long durationSeconds,
        String solutionUrl,
        CiStatus ciStatus
) {
}
