package io.github.obrenoxs.chamaodev.progress.service;

import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import io.github.obrenoxs.chamaodev.progress.dto.UserTicketResponse;
import io.github.obrenoxs.chamaodev.progress.enums.TicketStatus;
import io.github.obrenoxs.chamaodev.ticket.dto.PageResponse;
import io.github.obrenoxs.chamaodev.ticket.dto.TicketSummaryResponse;
import io.github.obrenoxs.chamaodev.ticket.enums.Difficulty;
import io.github.obrenoxs.chamaodev.ticket.enums.TicketType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ProgressListingIntegrationTest extends IntegrationTestBase {

    private long me;
    private long other;

    @Autowired
    private ProgressService progressService;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void seed() {
        cleanUp();
        me = insertUser(9_700_001L);
        other = insertUser(9_700_002L);
        jdbc.update("insert into tag (name) values ('sql'), ('jpa')");
        insertTicket(1, "EASY", "BUG", true);
        insertTicket(2, "EASY", "FEATURE", true);
        insertTicket(3, "EASY", "BUG", true);
        insertTicket(4, "EASY", "BUG", false);
        insertTicket(5, "HARD", "BUG", true);
        jdbc.update("insert into ticket_tag (ticket_id, tag_id) select 1, id from tag");
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from user_ticket");
        jdbc.update("delete from ticket_tag");
        jdbc.update("delete from ticket");
        jdbc.update("delete from tag");
        jdbc.update("delete from app_user where github_id in (9700001, 9700002)");
    }

    @Test
    void listAvailable_shouldReturnTheCatalogFormatWithSortedTags() {
        PageResponse<TicketSummaryResponse> page = progressService.listAvailable(me, Difficulty.EASY, null, 0, 10);

        assertThat(page.content()).extracting(TicketSummaryResponse::id).containsExactly(1L, 2L, 3L);
        assertThat(page.content().get(0).tags()).containsExactly("jpa", "sql");
        assertThat(page.content().get(1).tags()).isEmpty();
        assertThat(page.page()).isZero();
        assertThat(page.size()).isEqualTo(10);
        assertThat(page.totalElements()).isEqualTo(3);
        assertThat(page.totalPages()).isEqualTo(1);
    }

    @Test
    void listAvailable_shouldHideWhatTheUserStartedButNotWhatOthersStarted() {
        insertUserTicket(me, 1, "IN_PROGRESS", "2026-01-01T10:00:00Z", null);
        insertUserTicket(other, 2, "IN_PROGRESS", "2026-01-01T10:00:00Z", null);

        assertThat(progressService.listAvailable(me, Difficulty.EASY, null, 0, 10).content())
                .extracting(TicketSummaryResponse::id).containsExactly(2L, 3L);
        assertThat(progressService.listAvailable(other, Difficulty.EASY, null, 0, 10).content())
                .extracting(TicketSummaryResponse::id).containsExactly(1L, 3L);
    }

    @Test
    void listAvailable_shouldFilterByTypeAndPaginate() {
        assertThat(progressService.listAvailable(me, Difficulty.EASY, TicketType.BUG, 0, 10).content())
                .extracting(TicketSummaryResponse::id).containsExactly(1L, 3L);

        PageResponse<TicketSummaryResponse> second = progressService.listAvailable(me, Difficulty.EASY, null, 1, 2);
        assertThat(second.content()).extracting(TicketSummaryResponse::id).containsExactly(3L);
        assertThat(second.totalPages()).isEqualTo(2);
    }

    @Test
    void listMine_shouldOrderByStartDateAndShowOnlyMyRecords() {
        insertUserTicket(me, 1, "IN_PROGRESS", "2026-01-01T10:00:00Z", null);
        insertUserTicket(me, 2, "COMPLETED", "2026-01-03T10:00:00Z", "2026-01-03T11:00:00Z");
        insertUserTicket(other, 3, "IN_PROGRESS", "2026-01-05T10:00:00Z", null);

        List<UserTicketResponse> mine = progressService.listMine(me, null);

        assertThat(mine).extracting(UserTicketResponse::ticketId).containsExactly(2L, 1L);
        assertThat(mine.get(1).tags()).containsExactly("jpa", "sql");
        assertThat(mine.get(1).status()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(mine.get(0).solutionUrl()).isEqualTo("https://github.com/a/b");
    }

    @Test
    void listMine_shouldFilterByStatusAndOrderCompletedByCompletionDate() {
        insertUserTicket(me, 1, "COMPLETED", "2026-01-01T10:00:00Z", "2026-01-10T10:00:00Z");
        insertUserTicket(me, 2, "COMPLETED", "2026-01-02T10:00:00Z", "2026-01-05T10:00:00Z");
        insertUserTicket(me, 3, "IN_PROGRESS", "2026-01-03T10:00:00Z", null);

        assertThat(progressService.listMine(me, TicketStatus.COMPLETED))
                .extracting(UserTicketResponse::ticketId).containsExactly(1L, 2L);
        assertThat(progressService.listMine(me, TicketStatus.IN_PROGRESS))
                .extracting(UserTicketResponse::ticketId).containsExactly(3L);
        assertThat(progressService.listMine(other, null)).isEmpty();
    }

    @Test
    void listMine_shouldStillShowCompletedTicketsThatWereDeactivated() {
        insertUserTicket(me, 4, "COMPLETED", "2026-01-01T10:00:00Z", "2026-01-02T10:00:00Z");

        assertThat(progressService.listMine(me, null)).extracting(UserTicketResponse::ticketId).containsExactly(4L);
    }

    private long insertUser(long githubId) {
        return jdbc.queryForObject("insert into app_user (github_id, username) values (?, ?) returning id",
                Long.class, githubId, "listing-" + githubId);
    }

    private void insertTicket(long id, String difficulty, String type, boolean active) {
        jdbc.update("""
                insert into ticket (id, title, short_description, type, difficulty, template_repository_url, active)
                values (?, ?, 'desc', ?, ?, 'https://github.com/example/template', ?)
                """, id, "Ticket " + id, type, difficulty, active);
    }

    private void insertUserTicket(long userId, long ticketId, String status, String startedAt, String completedAt) {
        if (completedAt == null) {
            jdbc.update("insert into user_ticket (user_id, ticket_id, status, started_at) values (?, ?, ?, ?::timestamptz)",
                    userId, ticketId, status, startedAt);
        } else {
            jdbc.update("""
                    insert into user_ticket (user_id, ticket_id, status, started_at, completed_at, solution_url, ci_status, ci_checked_at)
                    values (?, ?, ?, ?::timestamptz, ?::timestamptz, 'https://github.com/a/b', 'PASSING', ?::timestamptz)
                    """, userId, ticketId, status, startedAt, completedAt, completedAt);
        }
    }
}
