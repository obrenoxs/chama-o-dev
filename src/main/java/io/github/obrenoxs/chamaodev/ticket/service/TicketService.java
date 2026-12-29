package io.github.obrenoxs.chamaodev.ticket.service;

import io.github.obrenoxs.chamaodev.shared.exception.BusinessException;
import io.github.obrenoxs.chamaodev.ticket.dto.AdminTicketResponse;
import io.github.obrenoxs.chamaodev.ticket.dto.CreateTicketRequest;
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

    private static final String TICKET_PRIMARY_KEY = "ticket_pkey";

    private final TicketRepository ticketRepository;
    private final TicketWriter ticketWriter;

    public TicketService(TicketRepository ticketRepository, TicketWriter ticketWriter) {
        this.ticketRepository = ticketRepository;
        this.ticketWriter = ticketWriter;
    }

    public AdminTicketResponse create(CreateTicketRequest request) {
        if (ticketRepository.existsById(request.id())) {
            throw alreadyExists();
        }
        try {
            return ticketWriter.create(request);
        } catch (TicketWriteConflictException first) {
            if (violatesPrimaryKey(first)) {
                throw alreadyExists();
            }
            try {
                return ticketWriter.create(request);
            } catch (TicketWriteConflictException second) {
                if (violatesPrimaryKey(second)) {
                    throw alreadyExists();
                }
                throw second;
            }
        }
    }

    @Transactional
    public AdminTicketResponse changeActive(Long id, boolean active) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "TICKET_NOT_FOUND", "Este chamado não existe"));
        if (active) {
            ticket.activate();
        } else {
            ticket.deactivate();
        }
        return AdminTicketResponse.from(ticket);
    }

    private static boolean violatesPrimaryKey(Throwable error) {
        for (Throwable current = error; current != null; current = current.getCause()) {
            if (current.getMessage() != null && current.getMessage().contains(TICKET_PRIMARY_KEY)) {
                return true;
            }
        }
        return false;
    }

    private static BusinessException alreadyExists() {
        return new BusinessException(HttpStatus.CONFLICT, "TICKET_ALREADY_EXISTS", "Já existe um chamado com este id");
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

        Page<TicketSummaryResponse> responses = pageTicket.map(TicketSummaryResponse::from);
        return PageResponse.from(responses);
    }

    @Transactional(readOnly = true)
    public TicketDetailResponse get(Long id) {
        Ticket ticket = ticketRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "TICKET_NOT_FOUND", "Este chamado não existe"));

        return toDetail(ticket);
    }

    @Transactional(readOnly = true)
    public TicketDetailResponse getIncludingInactive(Long id) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "TICKET_NOT_FOUND", "Este chamado não existe"));

        return toDetail(ticket);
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
