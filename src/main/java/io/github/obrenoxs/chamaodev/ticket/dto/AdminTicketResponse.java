package io.github.obrenoxs.chamaodev.ticket.dto;

import io.github.obrenoxs.chamaodev.ticket.entity.Tag;
import io.github.obrenoxs.chamaodev.ticket.entity.Ticket;
import io.github.obrenoxs.chamaodev.ticket.enums.Difficulty;
import io.github.obrenoxs.chamaodev.ticket.enums.TicketType;

import java.time.Instant;
import java.util.List;

public record AdminTicketResponse(
        Long id,
        String title,
        String shortDescription,
        TicketType type,
        Difficulty difficulty,
        String templateRepositoryUrl,
        List<String> tags,
        boolean active,
        Instant createdAt
) {

    public static AdminTicketResponse from(Ticket ticket) {
        return new AdminTicketResponse(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getShortDescription(),
                ticket.getType(),
                ticket.getDifficulty(),
                ticket.getTemplateRepositoryUrl(),
                ticket.getTags().stream().map(Tag::getName).sorted().toList(),
                ticket.isActive(),
                ticket.getCreatedAt()
        );
    }
}
