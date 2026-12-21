package io.github.obrenoxs.chamaodev.ticket.service;

import io.github.obrenoxs.chamaodev.shared.exception.BusinessException;
import io.github.obrenoxs.chamaodev.ticket.dto.PageResponse;
import io.github.obrenoxs.chamaodev.ticket.dto.TicketDetailResponse;
import io.github.obrenoxs.chamaodev.ticket.dto.TicketSummaryResponse;
import io.github.obrenoxs.chamaodev.ticket.entity.Tag;
import io.github.obrenoxs.chamaodev.ticket.entity.Ticket;
import io.github.obrenoxs.chamaodev.ticket.enums.Difficulty;
import io.github.obrenoxs.chamaodev.ticket.enums.TicketType;
import io.github.obrenoxs.chamaodev.ticket.repository.TicketRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TicketService {

    private final TicketRepository ticketRepository;

    public TicketService(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<TicketSummaryResponse> list(Difficulty difficulty, TicketType type, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);

        Page<Ticket> pageTicket;
        if (type == null) {
            pageTicket = ticketRepository.findByActiveTrueAndDifficultyOrderById(difficulty, pageable);
        } else {
            pageTicket = ticketRepository.findByActiveTrueAndDifficultyAndTypeOrderById(difficulty, type, pageable);
        }

        Page<TicketSummaryResponse> responses = pageTicket.map(this::toSummary);
        return PageResponse.from(responses);
    }

    @Transactional(readOnly = true)
    public TicketDetailResponse get(Long id) {
        Ticket ticket = ticketRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "TICKET_NOT_FOUND", "Este chamado não existe"));

        return toDetail(ticket);
    }

    private TicketSummaryResponse toSummary(Ticket ticket) {
        return new TicketSummaryResponse(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getShortDescription(),
                ticket.getType(),
                ticket.getDifficulty(),
                tagNames(ticket)
        );
    }

    private TicketDetailResponse toDetail(Ticket ticket) {
        return new TicketDetailResponse(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getShortDescription(),
                ticket.getType(),
                ticket.getDifficulty(),
                tagNames(ticket),
                ticket.getTemplateRepositoryUrl()
        );
    }

    private List<String> tagNames(Ticket ticket) {
        return ticket.getTags().stream()
                .map(Tag::getName)
                .sorted()
                .toList();
    }
}
