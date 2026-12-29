package io.github.obrenoxs.chamaodev.progress.service;

import io.github.obrenoxs.chamaodev.github.service.GitHubService;
import io.github.obrenoxs.chamaodev.progress.dto.CompletedSummaryResponse;
import io.github.obrenoxs.chamaodev.progress.dto.CompletedTicketResponse;
import io.github.obrenoxs.chamaodev.progress.entity.UserTicket;
import io.github.obrenoxs.chamaodev.progress.enums.CiStatus;
import io.github.obrenoxs.chamaodev.progress.enums.TicketStatus;
import io.github.obrenoxs.chamaodev.progress.repository.DifficultyCount;
import io.github.obrenoxs.chamaodev.progress.repository.TypeCount;
import io.github.obrenoxs.chamaodev.progress.repository.UserTicketRepository;
import io.github.obrenoxs.chamaodev.ticket.entity.Tag;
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

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProgressServiceSummaryTest {

    private static final Long USER_ID = 7L;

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

    @BeforeEach
    void setUp() {
        service = new ProgressService(userService, ticketService, userTicketRepository, userTicketWriter,
                solutionValidator, gitHubService, Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void getCompletedSummary_shouldReturnZerosForAllKeysAndEmptyListsWhenNothingIsCompleted() {
        when(userTicketRepository.findByUserAndStatusOrderByCompletedAt(USER_ID, TicketStatus.COMPLETED)).thenReturn(List.of());

        CompletedSummaryResponse summary = service.getCompletedSummary(USER_ID);

        assertThat(summary.totalCompleted()).isZero();
        assertThat(summary.byDifficulty()).containsOnlyKeys(Difficulty.values()).containsValues(0L, 0L, 0L);
        assertThat(summary.byType()).containsOnlyKeys(TicketType.values()).containsValues(0L, 0L);
        assertThat(summary.tags()).isEmpty();
        assertThat(summary.history()).isEmpty();
    }

    @Test
    void getCompletedSummary_shouldFillMissingKeysWithZeroAndSumTheTotal() {
        when(userTicketRepository.findByUserAndStatusOrderByCompletedAt(USER_ID, TicketStatus.COMPLETED)).thenReturn(List.of());
        when(userTicketRepository.countCompletedByDifficulty(USER_ID))
                .thenReturn(List.of(new DifficultyCount(Difficulty.EASY, 3), new DifficultyCount(Difficulty.HARD, 1)));
        when(userTicketRepository.countCompletedByType(USER_ID)).thenReturn(List.of(new TypeCount(TicketType.BUG, 4)));

        CompletedSummaryResponse summary = service.getCompletedSummary(USER_ID);

        assertThat(summary.totalCompleted()).isEqualTo(4);
        assertThat(summary.byDifficulty()).containsEntry(Difficulty.EASY, 3L)
                .containsEntry(Difficulty.MEDIUM, 0L).containsEntry(Difficulty.HARD, 1L);
        assertThat(summary.byType()).containsEntry(TicketType.BUG, 4L).containsEntry(TicketType.FEATURE, 0L);
        assertThat(summary.byDifficulty().keySet()).containsExactly(Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD);
    }

    @Test
    void getCompletedSummary_shouldMergeTagsWithoutRepetitionSortedAndKeepHistoryOrderWithDuration() {
        UserTicket newest = completed(1L, "Novo", Difficulty.EASY, TicketType.BUG,
                "2026-01-02T10:00:00Z", "2026-01-02T12:30:15Z", "sql", "jpa");
        UserTicket oldest = completed(2L, "Antigo", Difficulty.HARD, TicketType.FEATURE,
                "2026-01-01T10:00:00Z", "2026-01-01T10:00:00Z", "jpa", "rest");
        when(userTicketRepository.findByUserAndStatusOrderByCompletedAt(USER_ID, TicketStatus.COMPLETED))
                .thenReturn(List.of(newest, oldest));

        CompletedSummaryResponse summary = service.getCompletedSummary(USER_ID);

        assertThat(summary.tags()).containsExactly("jpa", "rest", "sql");
        assertThat(summary.history()).extracting(CompletedTicketResponse::ticketId).containsExactly(1L, 2L);
        CompletedTicketResponse first = summary.history().get(0);
        assertThat(first.durationSeconds()).isEqualTo(2 * 3600 + 30 * 60 + 15);
        assertThat(first.tags()).containsExactly("jpa", "sql");
        assertThat(first.ciStatus()).isEqualTo(CiStatus.PASSING);
        assertThat(first.solutionUrl()).isEqualTo("https://github.com/breno/solution");
        assertThat(summary.history().get(1).durationSeconds()).isZero();
    }

    @Test
    void getCompletedSummary_shouldIncludeTicketsThatWereDeactivated() {
        UserTicket record = completed(3L, "Desativado", Difficulty.MEDIUM, TicketType.BUG,
                "2026-01-01T10:00:00Z", "2026-01-01T11:00:00Z");
        when(userTicketRepository.findByUserAndStatusOrderByCompletedAt(USER_ID, TicketStatus.COMPLETED))
                .thenReturn(List.of(record));

        assertThat(service.getCompletedSummary(USER_ID).history()).hasSize(1);
    }

    private UserTicket completed(Long id, String title, Difficulty difficulty, TicketType type,
                                 String started, String completed, String... tags) {
        Ticket ticket = new Ticket(id, title, "desc", type, difficulty, "https://github.com/exemplo/t-" + id, false);
        for (String tag : tags) {
            ticket.getTags().add(new Tag(tag));
        }
        UserTicket record = UserTicket.start(user, ticket, Instant.parse(started));
        record.complete("https://github.com/breno/solution", CiStatus.PASSING, Instant.parse(completed));
        return record;
    }
}
