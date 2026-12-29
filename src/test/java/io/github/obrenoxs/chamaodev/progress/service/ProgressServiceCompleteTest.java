package io.github.obrenoxs.chamaodev.progress.service;

import io.github.obrenoxs.chamaodev.github.dto.GitHubRepositoryRef;
import io.github.obrenoxs.chamaodev.github.dto.GitHubWorkflowRun;
import io.github.obrenoxs.chamaodev.github.exception.GitHubUnavailableException;
import io.github.obrenoxs.chamaodev.github.exception.RepositoryNotFoundException;
import io.github.obrenoxs.chamaodev.github.service.GitHubService;
import io.github.obrenoxs.chamaodev.progress.dto.UserTicketResponse;
import io.github.obrenoxs.chamaodev.progress.entity.UserTicket;
import io.github.obrenoxs.chamaodev.progress.enums.CiStatus;
import io.github.obrenoxs.chamaodev.progress.enums.TicketStatus;
import io.github.obrenoxs.chamaodev.progress.repository.UserTicketRepository;
import io.github.obrenoxs.chamaodev.progress.service.SolutionValidator.ValidatedSolution;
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
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProgressServiceCompleteTest {

    private static final Long USER_ID = 7L;
    private static final Long TICKET_ID = 1L;
    private static final String URL = "https://github.com/breno/chamado-001";
    private static final String TEMPLATE_URL = "https://github.com/exemplo/chamado-1";
    private static final GitHubRepositoryRef REF = new GitHubRepositoryRef("breno", "chamado-001");
    private static final Instant STARTED = Instant.parse("2026-01-01T10:00:00Z");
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
            TEMPLATE_URL, true);
    private final TicketDetailResponse detail = new TicketDetailResponse(TICKET_ID, "Estorno", "desc",
            TicketType.BUG, Difficulty.EASY, List.of("jpa"), TEMPLATE_URL);

    @BeforeEach
    void setUp() {
        service = new ProgressService(userService, ticketService, userTicketRepository, userTicketWriter,
                solutionValidator, gitHubService, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void complete_shouldValidateReadTheCiAndRecordTheCompletion() {
        givenInProgressRecord();
        givenValidSolution();
        when(gitHubService.getLatestCompletedRun(REF, "main"))
                .thenReturn(Optional.of(new GitHubWorkflowRun("completed", "success")));
        when(userTicketWriter.complete(USER_ID, TICKET_ID, URL, CiStatus.PASSING, NOW)).thenReturn(completedRecord(CiStatus.PASSING));

        UserTicketResponse response = service.complete(USER_ID, TICKET_ID, "  " + URL + ".git ");

        assertThat(response.status()).isEqualTo(TicketStatus.COMPLETED);
        assertThat(response.solutionUrl()).isEqualTo(URL);
        assertThat(response.ciStatus()).isEqualTo(CiStatus.PASSING);
        assertThat(response.completedAt()).isEqualTo(NOW);
        assertThat(response.startedAt()).isEqualTo(STARTED);
        assertThat(response.title()).isEqualTo("Estorno");
        verify(solutionValidator).validate("  " + URL + ".git ", TEMPLATE_URL);
    }

    @Test
    void complete_shouldMapAFailingCi() {
        givenInProgressRecord();
        givenValidSolution();
        when(gitHubService.getLatestCompletedRun(REF, "main"))
                .thenReturn(Optional.of(new GitHubWorkflowRun("completed", "failure")));
        when(userTicketWriter.complete(USER_ID, TICKET_ID, URL, CiStatus.FAILING, NOW)).thenReturn(completedRecord(CiStatus.FAILING));

        assertThat(service.complete(USER_ID, TICKET_ID, URL).ciStatus()).isEqualTo(CiStatus.FAILING);
    }

    @Test
    void complete_shouldNotBlockWhenThereIsNoCiRunYet() {
        givenInProgressRecord();
        givenValidSolution();
        when(gitHubService.getLatestCompletedRun(REF, "main")).thenReturn(Optional.empty());
        when(userTicketWriter.complete(USER_ID, TICKET_ID, URL, CiStatus.UNAVAILABLE, NOW)).thenReturn(completedRecord(CiStatus.UNAVAILABLE));

        assertThat(service.complete(USER_ID, TICKET_ID, URL).ciStatus()).isEqualTo(CiStatus.UNAVAILABLE);
    }

    @Test
    void complete_shouldNotBlockWhenGitHubFailsWhileReadingTheCi() {
        givenInProgressRecord();
        givenValidSolution();
        when(gitHubService.getLatestCompletedRun(REF, "main")).thenThrow(new GitHubUnavailableException("timeout"));
        when(userTicketWriter.complete(USER_ID, TICKET_ID, URL, CiStatus.UNAVAILABLE, NOW)).thenReturn(completedRecord(CiStatus.UNAVAILABLE));

        assertThat(service.complete(USER_ID, TICKET_ID, URL).status()).isEqualTo(TicketStatus.COMPLETED);
    }

    @Test
    void complete_shouldNotBlockWhenTheRepositoryDisappearsWhileReadingTheCi() {
        givenInProgressRecord();
        givenValidSolution();
        when(gitHubService.getLatestCompletedRun(REF, "main")).thenThrow(new RepositoryNotFoundException("404"));
        when(userTicketWriter.complete(USER_ID, TICKET_ID, URL, CiStatus.UNAVAILABLE, NOW)).thenReturn(completedRecord(CiStatus.UNAVAILABLE));

        assertThat(service.complete(USER_ID, TICKET_ID, URL).ciStatus()).isEqualTo(CiStatus.UNAVAILABLE);
    }

    @Test
    void complete_shouldAnswer404AndTouchNothingWhenTheUserNeverStartedTheTicket() {
        when(userTicketRepository.findByUserIdAndTicketId(USER_ID, TICKET_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.complete(USER_ID, TICKET_ID, URL))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(ex.getCode()).isEqualTo("TICKET_NOT_FOUND");
                });
        verifyNoInteractions(solutionValidator, gitHubService, userTicketWriter);
    }

    @Test
    void complete_shouldAnswer409WithoutCallingGitHubWhenAlreadyCompleted() {
        when(userTicketRepository.findByUserIdAndTicketId(USER_ID, TICKET_ID)).thenReturn(Optional.of(completedRecord(CiStatus.PASSING)));

        assertThatThrownBy(() -> service.complete(USER_ID, TICKET_ID, URL))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("TICKET_NOT_IN_PROGRESS");
                });
        verifyNoInteractions(solutionValidator, gitHubService, userTicketWriter);
    }

    @Test
    void complete_shouldNotWriteWhenTheLinkIsRejected() {
        givenInProgressRecord();
        when(ticketService.getIncludingInactive(TICKET_ID)).thenReturn(detail);
        when(solutionValidator.validate(anyString(), anyString())).thenThrow(
                new BusinessException(HttpStatus.UNPROCESSABLE_ENTITY, "REPOSITORY_NOT_FROM_TEMPLATE", "x"));

        assertThatThrownBy(() -> service.complete(USER_ID, TICKET_ID, URL))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo("REPOSITORY_NOT_FROM_TEMPLATE"));
        verifyNoInteractions(gitHubService, userTicketWriter);
    }

    @Test
    void complete_shouldNotWriteWhenGitHubIsDownDuringValidation() {
        givenInProgressRecord();
        when(ticketService.getIncludingInactive(TICKET_ID)).thenReturn(detail);
        when(solutionValidator.validate(anyString(), anyString())).thenThrow(
                new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "GITHUB_UNAVAILABLE", "x"));

        assertThatThrownBy(() -> service.complete(USER_ID, TICKET_ID, URL))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
        verify(userTicketWriter, never()).complete(anyLong(), anyLong(), anyString(), any(), any());
    }

    @Test
    void complete_shouldLoseTheRaceWith409WhenTheStateChangedBeforeTheWrite() {
        givenInProgressRecord();
        givenValidSolution();
        when(gitHubService.getLatestCompletedRun(REF, "main")).thenReturn(Optional.empty());
        when(userTicketWriter.complete(USER_ID, TICKET_ID, URL, CiStatus.UNAVAILABLE, NOW))
                .thenThrow(new UserTicketStateChangedException("already completed"));

        assertThatThrownBy(() -> service.complete(USER_ID, TICKET_ID, URL))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("TICKET_NOT_IN_PROGRESS");
                });
    }

    @Test
    void complete_shouldLoseTheRaceWith409WhenTheVersionConflicts() {
        givenInProgressRecord();
        givenValidSolution();
        when(gitHubService.getLatestCompletedRun(REF, "main")).thenReturn(Optional.empty());
        when(userTicketWriter.complete(USER_ID, TICKET_ID, URL, CiStatus.UNAVAILABLE, NOW))
                .thenThrow(new ObjectOptimisticLockingFailureException(UserTicket.class, 1L));

        assertThatThrownBy(() -> service.complete(USER_ID, TICKET_ID, URL))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("TICKET_NOT_IN_PROGRESS");
                });
    }

    @Test
    void complete_shouldUseTheTicketEvenWhenItWasDeactivated() {
        givenInProgressRecord();
        givenValidSolution();
        when(gitHubService.getLatestCompletedRun(REF, "main")).thenReturn(Optional.empty());
        when(userTicketWriter.complete(USER_ID, TICKET_ID, URL, CiStatus.UNAVAILABLE, NOW)).thenReturn(completedRecord(CiStatus.UNAVAILABLE));

        service.complete(USER_ID, TICKET_ID, URL);

        verify(ticketService).getIncludingInactive(TICKET_ID);
        verify(ticketService, never()).get(anyLong());
    }

    private void givenInProgressRecord() {
        when(userTicketRepository.findByUserIdAndTicketId(USER_ID, TICKET_ID))
                .thenReturn(Optional.of(UserTicket.start(user, ticket, STARTED)));
    }

    private void givenValidSolution() {
        when(ticketService.getIncludingInactive(TICKET_ID)).thenReturn(detail);
        when(solutionValidator.validate(anyString(), anyString()))
                .thenReturn(new ValidatedSolution(URL, REF, "main"));
    }

    private UserTicket completedRecord(CiStatus ci) {
        UserTicket record = UserTicket.start(user, ticket, STARTED);
        record.complete(URL, ci, NOW);
        return record;
    }
}
