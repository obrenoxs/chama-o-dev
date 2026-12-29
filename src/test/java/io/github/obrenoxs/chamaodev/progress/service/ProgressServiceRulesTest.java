package io.github.obrenoxs.chamaodev.progress.service;

import io.github.obrenoxs.chamaodev.github.dto.GitHubRepositoryRef;
import io.github.obrenoxs.chamaodev.github.service.GitHubService;
import io.github.obrenoxs.chamaodev.progress.entity.UserTicket;
import io.github.obrenoxs.chamaodev.progress.enums.CiStatus;
import io.github.obrenoxs.chamaodev.progress.enums.TicketStatus;
import io.github.obrenoxs.chamaodev.progress.repository.UserTicketRepository;
import io.github.obrenoxs.chamaodev.progress.service.SolutionValidator.ValidatedSolution;
import io.github.obrenoxs.chamaodev.ticket.dto.PageResponse;
import io.github.obrenoxs.chamaodev.ticket.dto.TicketDetailResponse;
import io.github.obrenoxs.chamaodev.ticket.dto.TicketSummaryResponse;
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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProgressServiceRulesTest {

    private static final Long USER_ID = 7L;
    private static final Long TICKET_ID = 1L;
    private static final Instant NOW = Instant.parse("2026-01-01T12:00:00Z");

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

    @BeforeEach
    void setUp() {
        service = new ProgressService(userService, ticketService, userTicketRepository, userTicketWriter,
                solutionValidator, gitHubService, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void listAvailable_shouldUseTheQueryWithoutTypeWhenTypeIsNull() {
        Pageable pageable = PageRequest.of(2, 5);
        when(userTicketRepository.findAvailable(USER_ID, Difficulty.EASY, pageable))
                .thenReturn(new PageImpl<>(List.of(ticket), pageable, 11));

        PageResponse<TicketSummaryResponse> response = service.listAvailable(USER_ID, Difficulty.EASY, null, 2, 5);

        assertThat(response.content()).extracting(TicketSummaryResponse::id).containsExactly(TICKET_ID);
        assertThat(response.page()).isEqualTo(2);
        assertThat(response.totalElements()).isEqualTo(11);
    }

    @Test
    void listAvailable_shouldUseTheQueryWithTypeWhenInformed() {
        Pageable pageable = PageRequest.of(0, 10);
        when(userTicketRepository.findAvailableByType(USER_ID, Difficulty.HARD, TicketType.BUG, pageable))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        assertThat(service.listAvailable(USER_ID, Difficulty.HARD, TicketType.BUG, 0, 10).content()).isEmpty();
    }

    @Test
    void listMine_shouldRouteEachStatusToItsOwnQuery() {
        UserTicket inProgress = UserTicket.start(user, ticket, NOW);
        when(userTicketRepository.findAllByUser(USER_ID)).thenReturn(List.of(inProgress));
        when(userTicketRepository.findByUserAndStatusOrderByStartedAt(USER_ID, TicketStatus.IN_PROGRESS))
                .thenReturn(List.of(inProgress));
        when(userTicketRepository.findByUserAndStatusOrderByCompletedAt(USER_ID, TicketStatus.COMPLETED))
                .thenReturn(List.of());

        assertThat(service.listMine(USER_ID, null)).hasSize(1);
        assertThat(service.listMine(USER_ID, TicketStatus.IN_PROGRESS)).hasSize(1);
        assertThat(service.listMine(USER_ID, TicketStatus.COMPLETED)).isEmpty();
        verify(userTicketRepository).findAllByUser(USER_ID);
        verifyNoMoreInteractions(userTicketRepository);
    }

    @Test
    void complete_shouldNotTurnAnUnexpectedErrorIntoAConflict() {
        GitHubRepositoryRef ref = new GitHubRepositoryRef("breno", "chamado-001");
        when(userTicketRepository.findByUserIdAndTicketId(USER_ID, TICKET_ID))
                .thenReturn(Optional.of(UserTicket.start(user, ticket, NOW.minusSeconds(60))));
        when(ticketService.getIncludingInactive(TICKET_ID)).thenReturn(new TicketDetailResponse(TICKET_ID, "Estorno",
                "desc", TicketType.BUG, Difficulty.EASY, List.of(), ticket.getTemplateRepositoryUrl()));
        when(solutionValidator.validate(anyString(), anyString()))
                .thenReturn(new ValidatedSolution("https://github.com/breno/chamado-001", ref, "main"));
        when(gitHubService.getLatestCompletedRun(ref, "main")).thenReturn(Optional.empty());
        when(userTicketWriter.complete(any(), any(), anyString(), any(CiStatus.class), any()))
                .thenThrow(new IllegalStateException("bug"));

        assertThatThrownBy(() -> service.complete(USER_ID, TICKET_ID, "https://github.com/breno/chamado-001"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("bug");
    }
}
