package io.github.obrenoxs.chamaodev.ticket.dto;

import io.github.obrenoxs.chamaodev.ticket.enums.Difficulty;
import io.github.obrenoxs.chamaodev.ticket.enums.TicketType;

import java.util.List;

public record TicketDetailResponse(
        Long id,
        String title,
        String shortDescription,
        TicketType type,
        Difficulty difficulty,
        List<String> tags,
        String templateRepositoryUrl
) {}
