package io.github.obrenoxs.chamaodev.progress.service;

import io.github.obrenoxs.chamaodev.github.service.GitHubService;
import io.github.obrenoxs.chamaodev.progress.dto.UserTicketResponse;
import io.github.obrenoxs.chamaodev.progress.entity.UserTicket;
import io.github.obrenoxs.chamaodev.progress.enums.TicketStatus;
import io.github.obrenoxs.chamaodev.progress.repository.UserTicketRepository;
import io.github.obrenoxs.chamaodev.shared.exception.BusinessException;
import io.github.obrenoxs.chamaodev.ticket.dto.TicketDetailResponse;
import io.github.obrenoxs.chamaodev.ticket.entity.Ticket;
import io.github.obrenoxs.chamaodev.ticket.enums.Difficulty;
import io.github.obrenoxs.chamaodev.ticket.enums.TicketType;
import io.github.obrenoxs.chamaodev.ticket.service.TicketService;
import io.github.obrenoxs.chamaodev.user.entity.User;
import io.github.obrenoxs.chamaodev.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProgressServiceTest {

    private static final Long USER_ID = 7L;
    private static final Long TICKET_ID = 1L;
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Mock
    private UserService userService;
    @Mock
    private TicketService ticketService;
    @Mock
    private UserTicketRepository userTicketRepository;
    @Mock
    private UserTicketWriter userTicketWriter;
    @Mock
    private SolutionValidator solutionValidator;
    @Mock
    private GitHubService gitHubService;

    private ProgressService service;
    private final User user = new User(100L, "breno", "Breno", null);
    private final Ticket ticket = new Ticket(TICKET_ID, "Estorno", "desc", TicketType.BUG, Difficulty.EASY,
            "https://github.com/exemplo/chamado-1", true);
    private final TicketDetailResponse detail = new TicketDetailResponse(TICKET_ID, "Estorno", "desc",
            TicketType.BUG, Difficulty.EASY, List.of("jpa"), "https://github.com/exemplo/chamado-1");

    @BeforeEach
    void setUp() {
        service = new ProgressService(userService, ticketService, userTicketRepository, userTicketWriter,
                solutionValidator, gitHubService, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void start_shouldCreateTheRecordAndReturnTheResponse() {
        when(userService.requireUser(USER_ID)).thenReturn(user);
        when(ticketService.get(TICKET_ID)).thenReturn(detail);
        when(userTicketRepository.existsByUserIdAndTicketId(USER_ID, TICKET_ID)).thenReturn(false);
        when(userTicketWriter.start(user, TICKET_ID, NOW)).thenReturn(UserTicket.start(user, ticket, NOW));

        UserTicketResponse response = service.start(USER_ID, TICKET_ID);

        assertThat(response.ticketId()).isEqualTo(TICKET_ID);
        assertThat(response.title()).isEqualTo("Estorno");
        assertThat(response.tags()).containsExactly("jpa");
        assertThat(response.status()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(response.startedAt()).isEqualTo(NOW);
        assertThat(response.completedAt()).isNull();
        assertThat(response.solutionUrl()).isNull();
        assertThat(response.ciStatus()).isNull();
        assertThat(response.ciCheckedAt()).isNull();
    }

    @Test
    void start_shouldAnswer404WhenTheTicketDoesNotExistOrIsInactive() {
        when(userService.requireUser(USER_ID)).thenReturn(user);
        when(ticketService.get(TICKET_ID)).thenThrow(
                new BusinessException(HttpStatus.NOT_FOUND, "TICKET_NOT_FOUND", "Este chamado não existe"));

        assertThatThrownBy(() -> service.start(USER_ID, TICKET_ID))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(ex.getCode()).isEqualTo("TICKET_NOT_FOUND");
                });
        verifyNoInteractions(userTicketWriter);
    }

    @Test
    void start_shouldAnswer409WhenTheUserAlreadyStartedTheTicket() {
        when(userService.requireUser(USER_ID)).thenReturn(user);
        when(ticketService.get(TICKET_ID)).thenReturn(detail);
        when(userTicketRepository.existsByUserIdAndTicketId(USER_ID, TICKET_ID)).thenReturn(true);

        assertThatThrownBy(() -> service.start(USER_ID, TICKET_ID))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("TICKET_ALREADY_STARTED");
                });
        verify(userTicketWriter, never()).start(any(), anyLong(), any());
    }

    @Test
    void start_shouldTranslateTheDatabaseUniquenessViolationToAlreadyStarted() {
        when(userService.requireUser(USER_ID)).thenReturn(user);
        when(ticketService.get(TICKET_ID)).thenReturn(detail);
        when(userTicketRepository.existsByUserIdAndTicketId(USER_ID, TICKET_ID)).thenReturn(false);
        when(userTicketWriter.start(user, TICKET_ID, NOW)).thenThrow(new DataIntegrityViolationException(
                "could not execute statement",
                new RuntimeException("ERROR: duplicate key value violates unique constraint \"uq_user_ticket_user_id_ticket_id\"")));

        assertThatThrownBy(() -> service.start(USER_ID, TICKET_ID))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("TICKET_ALREADY_STARTED");
                });
    }

    @Test
    void start_shouldNotHideOtherIntegrityErrors() {
        when(userService.requireUser(USER_ID)).thenReturn(user);
        when(ticketService.get(TICKET_ID)).thenReturn(detail);
        when(userTicketWriter.start(user, TICKET_ID, NOW)).thenThrow(new DataIntegrityViolationException(
                "violates foreign key constraint \"user_ticket_ticket_id_fkey\""));

        assertThatThrownBy(() -> service.start(USER_ID, TICKET_ID))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void start_shouldAnswer401WhenTheAccountIsDeletedBetweenTheCheckAndTheInsert() {
        when(userService.requireUser(USER_ID)).thenReturn(user);
        when(ticketService.get(TICKET_ID)).thenReturn(detail);
        when(userTicketWriter.start(user, TICKET_ID, NOW)).thenThrow(new DataIntegrityViolationException(
                "could not execute statement",
                new RuntimeException("ERROR: insert or update on table \"user_ticket\" violates foreign key constraint \"user_ticket_user_id_fkey\"")));

        assertThatThrownBy(() -> service.start(USER_ID, TICKET_ID))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
                    assertThat(ex.getCode()).isEqualTo("INVALID_TOKEN");
                });
    }

    @Test
    void start_shouldAnswer401WithoutTouchingTheTicketWhenTheAccountNoLongerExists() {
        when(userService.requireUser(USER_ID)).thenThrow(
                new BusinessException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Token ausente ou inválido."));

        assertThatThrownBy(() -> service.start(USER_ID, TICKET_ID))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
        verifyNoInteractions(ticketService, userTicketWriter);
    }
}
