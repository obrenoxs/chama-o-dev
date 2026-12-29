package io.github.obrenoxs.chamaodev.progress.service;

import io.github.obrenoxs.chamaodev.github.dto.GitHubRepositoryRef;
import io.github.obrenoxs.chamaodev.github.dto.GitHubWorkflowRun;
import io.github.obrenoxs.chamaodev.github.exception.GitHubUnavailableException;
import io.github.obrenoxs.chamaodev.github.service.GitHubService;
import io.github.obrenoxs.chamaodev.progress.dto.UserTicketResponse;
import io.github.obrenoxs.chamaodev.progress.entity.UserTicket;
import io.github.obrenoxs.chamaodev.progress.enums.CiStatus;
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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProgressServiceUpdateSolutionTest {

    private static final Long USER_ID = 7L;
    private static final Long TICKET_ID = 1L;
    private static final String OLD_URL = "https://github.com/breno/chamado-001";
    private static final String NEW_URL = "https://github.com/breno/chamado-001-v2";
    private static final String TEMPLATE_URL = "https://github.com/exemplo/chamado-1";
    private static final GitHubRepositoryRef NEW_REF = new GitHubRepositoryRef("breno", "chamado-001-v2");
    private static final Instant STARTED = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant FIRST_COMPLETION = Instant.parse("2026-01-01T12:00:00Z");
    private static final Instant NOW = Instant.parse("2026-01-03T09:00:00Z");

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
    void updateSolution_shouldReplaceTheLinkAndRefreshTheCompletionDateKeepingTheStartDate() {
        givenCompletedRecord();
        givenValidNewSolution();
        when(gitHubService.getLatestCompletedRun(NEW_REF, "main"))
                .thenReturn(Optional.of(new GitHubWorkflowRun("completed", "success")));
        UserTicket updated = completedRecord();
        updated.updateSolution(NEW_URL, CiStatus.PASSING, NOW);
        when(userTicketWriter.updateSolution(USER_ID, TICKET_ID, NEW_URL, CiStatus.PASSING, NOW)).thenReturn(updated);

        UserTicketResponse response = service.updateSolution(USER_ID, TICKET_ID, NEW_URL);

        assertThat(response.solutionUrl()).isEqualTo(NEW_URL);
        assertThat(response.completedAt()).isEqualTo(NOW);
        assertThat(response.ciCheckedAt()).isEqualTo(NOW);
        assertThat(response.startedAt()).isEqualTo(STARTED);
        assertThat(response.ciStatus()).isEqualTo(CiStatus.PASSING);
    }

    @Test
    void updateSolution_shouldAcceptResendingTheSameLinkToReadTheCiAgain() {
        givenCompletedRecord();
        when(ticketService.getIncludingInactive(TICKET_ID)).thenReturn(detail);
        GitHubRepositoryRef sameRef = new GitHubRepositoryRef("breno", "chamado-001");
        when(solutionValidator.validate(anyString(), anyString())).thenReturn(new ValidatedSolution(OLD_URL, sameRef, "main"));
        when(gitHubService.getLatestCompletedRun(sameRef, "main"))
                .thenReturn(Optional.of(new GitHubWorkflowRun("completed", "failure")));
        UserTicket updated = completedRecord();
        updated.updateSolution(OLD_URL, CiStatus.FAILING, NOW);
        when(userTicketWriter.updateSolution(USER_ID, TICKET_ID, OLD_URL, CiStatus.FAILING, NOW)).thenReturn(updated);

        assertThat(service.updateSolution(USER_ID, TICKET_ID, OLD_URL).ciStatus()).isEqualTo(CiStatus.FAILING);
    }

    @Test
    void updateSolution_shouldNotBlockWhenGitHubFailsWhileReadingTheCi() {
        givenCompletedRecord();
        givenValidNewSolution();
        when(gitHubService.getLatestCompletedRun(NEW_REF, "main")).thenThrow(new GitHubUnavailableException("timeout"));
        UserTicket updated = completedRecord();
        updated.updateSolution(NEW_URL, CiStatus.UNAVAILABLE, NOW);
        when(userTicketWriter.updateSolution(USER_ID, TICKET_ID, NEW_URL, CiStatus.UNAVAILABLE, NOW)).thenReturn(updated);

        assertThat(service.updateSolution(USER_ID, TICKET_ID, NEW_URL).ciStatus()).isEqualTo(CiStatus.UNAVAILABLE);
    }

    @Test
    void updateSolution_shouldAnswer404WhenTheUserNeverStartedTheTicket() {
        when(userTicketRepository.findByUserIdAndTicketId(USER_ID, TICKET_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateSolution(USER_ID, TICKET_ID, NEW_URL))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(ex.getCode()).isEqualTo("TICKET_NOT_FOUND");
                });
        verifyNoInteractions(solutionValidator, gitHubService, userTicketWriter);
    }

    @Test
    void updateSolution_shouldAnswer409WhenTheTicketIsStillInProgress() {
        when(userTicketRepository.findByUserIdAndTicketId(USER_ID, TICKET_ID))
                .thenReturn(Optional.of(UserTicket.start(user, ticket, STARTED)));

        assertThatThrownBy(() -> service.updateSolution(USER_ID, TICKET_ID, NEW_URL))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("TICKET_NOT_COMPLETED");
                });
        verifyNoInteractions(solutionValidator, gitHubService, userTicketWriter);
    }

    @Test
    void updateSolution_shouldKeepThePreviousLinkWhenTheNewOneIsRejected() {
        givenCompletedRecord();
        when(ticketService.getIncludingInactive(TICKET_ID)).thenReturn(detail);
        when(solutionValidator.validate(anyString(), anyString())).thenThrow(
                new BusinessException(HttpStatus.UNPROCESSABLE_ENTITY, "REPOSITORY_NOT_FROM_TEMPLATE", "x"));

        assertThatThrownBy(() -> service.updateSolution(USER_ID, TICKET_ID, NEW_URL))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo("REPOSITORY_NOT_FROM_TEMPLATE"));
        verifyNoInteractions(gitHubService, userTicketWriter);
    }

    @Test
    void updateSolution_shouldAnswerConcurrentUpdateWhenTheVersionConflicts() {
        givenCompletedRecord();
        givenValidNewSolution();
        when(gitHubService.getLatestCompletedRun(NEW_REF, "main")).thenReturn(Optional.empty());
        when(userTicketWriter.updateSolution(USER_ID, TICKET_ID, NEW_URL, CiStatus.UNAVAILABLE, NOW))
                .thenThrow(new ObjectOptimisticLockingFailureException(UserTicket.class, 1L));

        assertThatThrownBy(() -> service.updateSolution(USER_ID, TICKET_ID, NEW_URL))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("TICKET_CONCURRENT_UPDATE");
                });
    }

    @Test
    void updateSolution_shouldAnswerNotCompletedWhenTheStateChangedBeforeTheWrite() {
        givenCompletedRecord();
        givenValidNewSolution();
        when(gitHubService.getLatestCompletedRun(NEW_REF, "main")).thenReturn(Optional.empty());
        when(userTicketWriter.updateSolution(USER_ID, TICKET_ID, NEW_URL, CiStatus.UNAVAILABLE, NOW))
                .thenThrow(new UserTicketStateChangedException("no longer completed"));

        assertThatThrownBy(() -> service.updateSolution(USER_ID, TICKET_ID, NEW_URL))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo("TICKET_NOT_COMPLETED"));
    }

    @Test
    void updateSolution_shouldWorkForADeactivatedTicket() {
        givenCompletedRecord();
        givenValidNewSolution();
        when(gitHubService.getLatestCompletedRun(NEW_REF, "main")).thenReturn(Optional.empty());
        UserTicket updated = completedRecord();
        updated.updateSolution(NEW_URL, CiStatus.UNAVAILABLE, NOW);
        when(userTicketWriter.updateSolution(USER_ID, TICKET_ID, NEW_URL, CiStatus.UNAVAILABLE, NOW)).thenReturn(updated);

        service.updateSolution(USER_ID, TICKET_ID, NEW_URL);

        verify(ticketService).getIncludingInactive(TICKET_ID);
    }

    private void givenCompletedRecord() {
        when(userTicketRepository.findByUserIdAndTicketId(USER_ID, TICKET_ID)).thenReturn(Optional.of(completedRecord()));
    }

    private void givenValidNewSolution() {
        when(ticketService.getIncludingInactive(TICKET_ID)).thenReturn(detail);
        when(solutionValidator.validate(anyString(), anyString())).thenReturn(new ValidatedSolution(NEW_URL, NEW_REF, "main"));
    }

    private UserTicket completedRecord() {
        UserTicket record = UserTicket.start(user, ticket, STARTED);
        record.complete(OLD_URL, CiStatus.FAILING, FIRST_COMPLETION);
        return record;
    }
}
