package io.github.obrenoxs.chamaodev.progress.dto;

import io.github.obrenoxs.chamaodev.progress.entity.UserTicket;
import io.github.obrenoxs.chamaodev.progress.enums.CiStatus;
import io.github.obrenoxs.chamaodev.progress.enums.TicketStatus;
import io.github.obrenoxs.chamaodev.ticket.dto.TicketSummaryResponse;
import io.github.obrenoxs.chamaodev.ticket.enums.Difficulty;
import io.github.obrenoxs.chamaodev.ticket.enums.TicketType;

import java.time.Instant;
import java.util.List;

public record UserTicketResponse(
        Long ticketId,
        String title,
        String shortDescription,
        TicketType type,
        Difficulty difficulty,
        List<String> tags,
        TicketStatus status,
        Instant startedAt,
        Instant completedAt,
        String solutionUrl,
        CiStatus ciStatus,
        Instant ciCheckedAt
) {

    public static UserTicketResponse of(TicketSummaryResponse ticket, UserTicket userTicket) {
        return new UserTicketResponse(
                ticket.id(),
                ticket.title(),
                ticket.shortDescription(),
                ticket.type(),
                ticket.difficulty(),
                ticket.tags(),
                userTicket.getStatus(),
                userTicket.getStartedAt(),
                userTicket.getCompletedAt(),
                userTicket.getSolutionUrl(),
                userTicket.getCiStatus(),
                userTicket.getCiCheckedAt()
        );
    }
}
