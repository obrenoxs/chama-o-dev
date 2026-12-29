package io.github.obrenoxs.chamaodev.profile.dto;

import io.github.obrenoxs.chamaodev.progress.enums.CiStatus;

import java.time.Instant;
import java.util.List;

public record ProfileTicketResponse(
        Long ticketId,
        String title,
        String difficulty,
        String type,
        List<String> tags,
        Instant startedAt,
        Instant completedAt,
        long durationSeconds,
        String solutionUrl,
        CiStatus ciStatus
) {
}
