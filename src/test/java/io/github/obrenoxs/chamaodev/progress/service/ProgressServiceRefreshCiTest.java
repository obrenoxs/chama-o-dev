package io.github.obrenoxs.chamaodev.progress.service;

import io.github.obrenoxs.chamaodev.github.dto.GitHubRepositoryInfo;
import io.github.obrenoxs.chamaodev.github.dto.GitHubRepositoryRef;
import io.github.obrenoxs.chamaodev.github.dto.GitHubWorkflowRun;
import io.github.obrenoxs.chamaodev.github.exception.GitHubUnavailableException;
import io.github.obrenoxs.chamaodev.github.exception.RepositoryNotFoundException;
import io.github.obrenoxs.chamaodev.github.service.GitHubService;
import io.github.obrenoxs.chamaodev.progress.dto.UserTicketResponse;
import io.github.obrenoxs.chamaodev.progress.entity.UserTicket;
import io.github.obrenoxs.chamaodev.progress.enums.CiStatus;
import io.github.obrenoxs.chamaodev.progress.repository.UserTicketRepository;
import io.github.obrenoxs.chamaodev.shared.exception.BusinessException;
import io.github.obrenoxs.chamaodev.ticket.dto.TicketDetailResponse;
import io.github.obrenoxs.chamaodev.ticket.entity.Ticket;
import io.github.obrenoxs.chamaodev.ticket.enums.Difficulty;
import io.github.obrenoxs.chamaodev.ticket.enums.TicketType;
import io.github.obrenoxs.chamaodev.ticket.service.TicketService;
import io.github.obrenoxs.chamaodev.user.entity.User;
import io.github.obrenoxs.chamaodev.user.service.UserService;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProgressServiceRefreshCiTest {

    private static final Long USER_ID = 7L;
    private static final Long TICKET_ID = 1L;
    private static final String URL = "https://github.com/breno/chamado-001";
    private static final GitHubRepositoryRef REF = new GitHubRepositoryRef("breno", "chamado-001");
    private static final Instant STARTED = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant CHECKED = Instant.parse("2026-01-01T12:00:00Z");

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

    private final User user = new User(100L, "breno", "Breno", null);
    private final Ticket ticket = new Ticket(TICKET_ID, "Estorno", "desc", TicketType.BUG, Difficulty.EASY,
            "https://github.com/exemplo/chamado-1", true);
    private final TicketDetailResponse detail = new TicketDetailResponse(TICKET_ID, "Estorno", "desc",
            TicketType.BUG, Difficulty.EASY, List.of("jpa"), "https://github.com/exemplo/chamado-1");

    private ProgressService serviceAt(Instant now) {
        return new ProgressService(userService, ticketService, userTicketRepository, userTicketWriter,
                solutionValidator, gitHubService, Clock.fixed(now, ZoneOffset.UTC));
    }

    private UserTicket completed(CiStatus ci) {
        UserTicket record = UserTicket.start(user, ticket, STARTED);
        record.complete(URL, ci, CHECKED);
        return record;
    }

    private void givenRecord(UserTicket record) {
        when(userTicketRepository.findByUserIdAndTicketId(USER_ID, TICKET_ID)).thenReturn(Optional.of(record));
    }

    private static GitHubRepositoryInfo info(boolean isPrivate) {
        return new GitHubRepositoryInfo("breno/chamado-001", isPrivate, "develop", "x/y", false);
    }

    @Test
    void refreshCi_shouldAnswer429At59SecondsAndNotCallGitHub() {
        givenRecord(completed(CiStatus.FAILING));

        assertThatThrownBy(() -> serviceAt(CHECKED.plusSeconds(59)).refreshCi(USER_ID, TICKET_ID))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
                    assertThat(ex.getCode()).isEqualTo("CI_REFRESH_TOO_SOON");
                });
        verifyNoInteractions(gitHubService, userTicketWriter);
    }

    @Test
    void refreshCi_shouldBeAllowedAtExactly60SecondsUsingTheDefaultBranch() {
        Instant now = CHECKED.plusSeconds(60);
        givenRecord(completed(CiStatus.FAILING));
        when(ticketService.getIncludingInactive(TICKET_ID)).thenReturn(detail);
        when(gitHubService.getRepository(REF)).thenReturn(info(false));
        when(gitHubService.getLatestCompletedRun(REF, "develop"))
                .thenReturn(Optional.of(new GitHubWorkflowRun("completed", "success")));
        UserTicket updated = completed(CiStatus.FAILING);
        updated.updateCi(CiStatus.PASSING, now);
        when(userTicketWriter.refreshCi(USER_ID, TICKET_ID, CiStatus.PASSING, now)).thenReturn(updated);

        UserTicketResponse response = serviceAt(now).refreshCi(USER_ID, TICKET_ID);

        assertThat(response.ciStatus()).isEqualTo(CiStatus.PASSING);
        assertThat(response.ciCheckedAt()).isEqualTo(now);
        assertThat(response.completedAt()).isEqualTo(CHECKED);
    }

    @Test
    void refreshCi_shouldKeepThePreviousValueAndAnswer503WhenGitHubFailsOnTheRepository() {
        givenRecord(completed(CiStatus.PASSING));
        when(ticketService.getIncludingInactive(TICKET_ID)).thenReturn(detail);
        when(gitHubService.getRepository(REF)).thenThrow(new GitHubUnavailableException("timeout"));

        assertThatThrownBy(() -> serviceAt(CHECKED.plusSeconds(61)).refreshCi(USER_ID, TICKET_ID))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                    assertThat(ex.getCode()).isEqualTo("GITHUB_UNAVAILABLE");
                });
        verifyNoInteractions(userTicketWriter);
    }

    @Test
    void refreshCi_shouldKeepThePreviousValueAndAnswer503WhenGitHubFailsOnTheRun() {
        givenRecord(completed(CiStatus.PASSING));
        when(ticketService.getIncludingInactive(TICKET_ID)).thenReturn(detail);
        when(gitHubService.getRepository(REF)).thenReturn(info(false));
        when(gitHubService.getLatestCompletedRun(REF, "develop")).thenThrow(new GitHubUnavailableException("timeout"));

        assertThatThrownBy(() -> serviceAt(CHECKED.plusSeconds(61)).refreshCi(USER_ID, TICKET_ID))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
        verifyNoInteractions(userTicketWriter);
    }

    @Test
    void refreshCi_shouldWriteUnavailableWhenTheRepositoryIsGone() {
        Instant now = CHECKED.plusSeconds(120);
        givenRecord(completed(CiStatus.PASSING));
        when(ticketService.getIncludingInactive(TICKET_ID)).thenReturn(detail);
        when(gitHubService.getRepository(REF)).thenThrow(new RepositoryNotFoundException("404"));
        UserTicket updated = completed(CiStatus.PASSING);
        updated.updateCi(CiStatus.UNAVAILABLE, now);
        when(userTicketWriter.refreshCi(USER_ID, TICKET_ID, CiStatus.UNAVAILABLE, now)).thenReturn(updated);

        assertThat(serviceAt(now).refreshCi(USER_ID, TICKET_ID).ciStatus()).isEqualTo(CiStatus.UNAVAILABLE);
        verify(gitHubService, never()).getLatestCompletedRun(any(), any());
    }

    @Test
    void refreshCi_shouldWriteUnavailableWhenTheRepositoryBecamePrivate() {
        Instant now = CHECKED.plusSeconds(120);
        givenRecord(completed(CiStatus.PASSING));
        when(ticketService.getIncludingInactive(TICKET_ID)).thenReturn(detail);
        when(gitHubService.getRepository(REF)).thenReturn(info(true));
        UserTicket updated = completed(CiStatus.PASSING);
        updated.updateCi(CiStatus.UNAVAILABLE, now);
        when(userTicketWriter.refreshCi(USER_ID, TICKET_ID, CiStatus.UNAVAILABLE, now)).thenReturn(updated);

        assertThat(serviceAt(now).refreshCi(USER_ID, TICKET_ID).ciStatus()).isEqualTo(CiStatus.UNAVAILABLE);
        verify(gitHubService, never()).getLatestCompletedRun(any(), any());
    }

    @Test
    void refreshCi_shouldWriteUnavailableWhenThereIsNoCompletedRun() {
        Instant now = CHECKED.plusSeconds(120);
        givenRecord(completed(CiStatus.PASSING));
        when(ticketService.getIncludingInactive(TICKET_ID)).thenReturn(detail);
        when(gitHubService.getRepository(REF)).thenReturn(info(false));
        when(gitHubService.getLatestCompletedRun(REF, "develop")).thenReturn(Optional.empty());
        UserTicket updated = completed(CiStatus.PASSING);
        updated.updateCi(CiStatus.UNAVAILABLE, now);
        when(userTicketWriter.refreshCi(USER_ID, TICKET_ID, CiStatus.UNAVAILABLE, now)).thenReturn(updated);

        assertThat(serviceAt(now).refreshCi(USER_ID, TICKET_ID).ciStatus()).isEqualTo(CiStatus.UNAVAILABLE);
    }

    @Test
    void refreshCi_shouldAnswer404WhenThereIsNoRecord() {
        when(userTicketRepository.findByUserIdAndTicketId(USER_ID, TICKET_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> serviceAt(CHECKED).refreshCi(USER_ID, TICKET_ID))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo("TICKET_NOT_FOUND"));
        verifyNoInteractions(gitHubService, userTicketWriter);
    }

    @Test
    void refreshCi_shouldAnswer409WhenTheTicketIsStillInProgress() {
        givenRecord(UserTicket.start(user, ticket, STARTED));

        assertThatThrownBy(() -> serviceAt(CHECKED).refreshCi(USER_ID, TICKET_ID))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("TICKET_NOT_COMPLETED");
                });
        verifyNoInteractions(gitHubService, userTicketWriter);
    }

    @Test
    void refreshCi_shouldAnswerNotCompletedWhenTheStateChangedBeforeTheWrite() {
        Instant now = CHECKED.plusSeconds(120);
        givenRecord(completed(CiStatus.PASSING));
        when(ticketService.getIncludingInactive(TICKET_ID)).thenReturn(detail);
        when(gitHubService.getRepository(REF)).thenReturn(info(false));
        when(gitHubService.getLatestCompletedRun(REF, "develop")).thenReturn(Optional.empty());
        when(userTicketWriter.refreshCi(anyLong(), anyLong(), any(), any()))
                .thenThrow(new UserTicketStateChangedException("no longer completed"));

        assertThatThrownBy(() -> serviceAt(now).refreshCi(USER_ID, TICKET_ID))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("TICKET_NOT_COMPLETED");
                });
    }

    @Test
    void refreshCi_shouldAnswerConcurrentUpdateOnVersionConflict() {
        Instant now = CHECKED.plusSeconds(120);
        givenRecord(completed(CiStatus.PASSING));
        when(ticketService.getIncludingInactive(TICKET_ID)).thenReturn(detail);
        when(gitHubService.getRepository(REF)).thenReturn(info(false));
        when(gitHubService.getLatestCompletedRun(REF, "develop")).thenReturn(Optional.empty());
        when(userTicketWriter.refreshCi(anyLong(), anyLong(), any(), any()))
                .thenThrow(new ObjectOptimisticLockingFailureException(UserTicket.class, 1L));

        assertThatThrownBy(() -> serviceAt(now).refreshCi(USER_ID, TICKET_ID))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("TICKET_CONCURRENT_UPDATE");
                });
    }
}
