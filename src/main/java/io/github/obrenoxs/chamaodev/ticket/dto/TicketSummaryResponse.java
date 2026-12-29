package io.github.obrenoxs.chamaodev.ticket.dto;

import io.github.obrenoxs.chamaodev.ticket.entity.Tag;
import io.github.obrenoxs.chamaodev.ticket.entity.Ticket;
import io.github.obrenoxs.chamaodev.ticket.enums.Difficulty;
import io.github.obrenoxs.chamaodev.ticket.enums.TicketType;

import java.util.List;

public record TicketSummaryResponse(
        Long id,
        String title,
        String shortDescription,
        TicketType type,
        Difficulty difficulty,
        List<String> tags
) {

    public static TicketSummaryResponse from(Ticket ticket) {
        return new TicketSummaryResponse(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getShortDescription(),
                ticket.getType(),
                ticket.getDifficulty(),
                ticket.getTags().stream().map(Tag::getName).sorted().toList()
        );
    }
}
