package io.github.obrenoxs.chamaodev.progress.service;

import io.github.obrenoxs.chamaodev.progress.dto.UserTicketResponse;
import io.github.obrenoxs.chamaodev.progress.entity.UserTicket;
import io.github.obrenoxs.chamaodev.progress.enums.TicketStatus;
import io.github.obrenoxs.chamaodev.progress.repository.UserTicketRepository;
import io.github.obrenoxs.chamaodev.shared.exception.BusinessException;
import io.github.obrenoxs.chamaodev.ticket.dto.PageResponse;
import io.github.obrenoxs.chamaodev.ticket.dto.TicketDetailResponse;
import io.github.obrenoxs.chamaodev.ticket.dto.TicketSummaryResponse;
import io.github.obrenoxs.chamaodev.ticket.entity.Ticket;
import io.github.obrenoxs.chamaodev.ticket.enums.Difficulty;
import io.github.obrenoxs.chamaodev.ticket.enums.TicketType;
import io.github.obrenoxs.chamaodev.ticket.service.TicketService;
import io.github.obrenoxs.chamaodev.user.entity.User;
import io.github.obrenoxs.chamaodev.user.service.UserService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;

@Service
public class ProgressService {

    private static final String UNIQUE_USER_TICKET = "uq_user_ticket_user_id_ticket_id";

    private final UserService userService;
    private final TicketService ticketService;
    private final UserTicketRepository userTicketRepository;
    private final UserTicketWriter userTicketWriter;
    private final Clock clock;

    public ProgressService(UserService userService, TicketService ticketService,
                           UserTicketRepository userTicketRepository, UserTicketWriter userTicketWriter,
                           Clock clock) {
        this.userService = userService;
        this.ticketService = ticketService;
        this.userTicketRepository = userTicketRepository;
        this.userTicketWriter = userTicketWriter;
        this.clock = clock;
    }

    public UserTicketResponse start(Long userId, Long ticketId) {
        User user = userService.requireUser(userId);
        TicketDetailResponse ticket = ticketService.get(ticketId);

        if (userTicketRepository.existsByUserIdAndTicketId(userId, ticketId)) {
            throw alreadyStarted();
        }

        UserTicket saved;
        try {
            saved = userTicketWriter.start(user, ticketId, clock.instant());
        } catch (DataIntegrityViolationException e) {
            if (violatesUniqueUserTicket(e)) {
                throw alreadyStarted();
            }
            throw e;
        }
        return UserTicketResponse.of(summaryOf(ticket), saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<TicketSummaryResponse> listAvailable(
            Long userId, Difficulty difficulty, TicketType type, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size);
        Page<Ticket> available = type == null
                ? userTicketRepository.findAvailable(userId, difficulty, pageable)
                : userTicketRepository.findAvailableByType(userId, difficulty, type, pageable);
        return PageResponse.from(available.map(TicketSummaryResponse::from));
    }

    @Transactional(readOnly = true)
    public List<UserTicketResponse> listMine(Long userId, TicketStatus status) {
        List<UserTicket> records = switch (status) {
            case null -> userTicketRepository.findAllByUser(userId);
            case IN_PROGRESS -> userTicketRepository.findByUserAndStatusOrderByStartedAt(userId, status);
            case COMPLETED -> userTicketRepository.findByUserAndStatusOrderByCompletedAt(userId, status);
        };
        return records.stream()
                .map(record -> UserTicketResponse.of(TicketSummaryResponse.from(record.getTicket()), record))
                .toList();
    }

    private static TicketSummaryResponse summaryOf(TicketDetailResponse ticket) {
        return new TicketSummaryResponse(ticket.id(), ticket.title(), ticket.shortDescription(),
                ticket.type(), ticket.difficulty(), ticket.tags());
    }

    private static boolean violatesUniqueUserTicket(Throwable error) {
        for (Throwable current = error; current != null; current = current.getCause()) {
            if (current.getMessage() != null && current.getMessage().contains(UNIQUE_USER_TICKET)) {
                return true;
            }
        }
        return false;
    }

    private static BusinessException alreadyStarted() {
        return new BusinessException(HttpStatus.CONFLICT, "TICKET_ALREADY_STARTED", "Você já iniciou este chamado");
    }
}
