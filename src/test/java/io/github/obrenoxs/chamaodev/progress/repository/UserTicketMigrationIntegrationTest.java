package io.github.obrenoxs.chamaodev.progress.repository;

import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserTicketMigrationIntegrationTest extends IntegrationTestBase {

    private static final long GITHUB_ID = 9_400_001L;
    private static final long TICKET_ID = 9_400_001L;
    private static final String STARTED = "2026-01-01T10:00:00Z";
    private static final String LATER = "2026-01-01T12:00:00Z";
    private static final String EARLIER = "2026-01-01T08:00:00Z";

    @Autowired
    private JdbcTemplate jdbc;

    private long userId;

    @BeforeEach
    void setUp() {
        cleanUp();
        userId = jdbc.queryForObject(
                "insert into app_user (github_id, username) values (?, 'migration-test') returning id", Long.class, GITHUB_ID);
        jdbc.update("""
                insert into ticket (id, title, short_description, type, difficulty, template_repository_url)
                values (?, 'Migration test', 'desc', 'BUG', 'EASY', 'https://github.com/example/template')
                """, TICKET_ID);
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from user_ticket where ticket_id = ?", TICKET_ID);
        jdbc.update("delete from ticket where id = ?", TICKET_ID);
        jdbc.update("delete from app_user where github_id = ?", GITHUB_ID);
    }

    @Test
    void shouldAcceptValidInProgressRecordWithVersionZero() {
        insert("IN_PROGRESS", STARTED, null, null, null, null);

        assertThat(jdbc.queryForObject("select version from user_ticket where user_id = ?", Long.class, userId)).isZero();
    }

    @Test
    void shouldAcceptValidCompletedRecord() {
        insert("COMPLETED", STARTED, LATER, "https://github.com/a/b", "PASSING", LATER);

        assertThat(count()).isEqualTo(1);
    }

    @Test
    void shouldAcceptCompletedRecordWithCompletedAtEqualToStartedAt() {
        insert("COMPLETED", STARTED, STARTED, "https://github.com/a/b", "UNAVAILABLE", STARTED);

        assertThat(count()).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"completed_at", "solution_url", "ci_status", "ci_checked_at"})
    void shouldRejectInProgressRecordWithAnyCompletionField(String column) {
        String completedAt = column.equals("completed_at") ? LATER : null;
        String solution = column.equals("solution_url") ? "https://github.com/a/b" : null;
        String ci = column.equals("ci_status") ? "PASSING" : null;
        String checked = column.equals("ci_checked_at") ? LATER : null;

        assertThatThrownBy(() -> insert("IN_PROGRESS", STARTED, completedAt, solution, ci, checked))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_user_ticket_in_progress");
    }

    @ParameterizedTest
    @ValueSource(strings = {"completed_at", "solution_url", "ci_status", "ci_checked_at"})
    void shouldRejectCompletedRecordMissingAnyCompletionField(String column) {
        String completedAt = column.equals("completed_at") ? null : LATER;
        String solution = column.equals("solution_url") ? null : "https://github.com/a/b";
        String ci = column.equals("ci_status") ? null : "PASSING";
        String checked = column.equals("ci_checked_at") ? null : LATER;

        assertThatThrownBy(() -> insert("COMPLETED", STARTED, completedAt, solution, ci, checked))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_user_ticket_completed");
    }

    @Test
    void shouldRejectCompletedBeforeStarted() {
        assertThatThrownBy(() -> insert("COMPLETED", STARTED, EARLIER, "https://github.com/a/b", "PASSING", LATER))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_user_ticket_completed");
    }

    @Test
    void shouldRejectDuplicatedUserAndTicketPair() {
        insert("IN_PROGRESS", STARTED, null, null, null, null);

        assertThatThrownBy(() -> insert("IN_PROGRESS", STARTED, null, null, null, null))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uq_user_ticket_user_id_ticket_id");
    }

    @Test
    void shouldRejectInvalidCiStatus() {
        assertThatThrownBy(() -> insert("COMPLETED", STARTED, LATER, "https://github.com/a/b", "GREEN", LATER))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_user_ticket_ci_status");
    }

    @Test
    void shouldRejectInvalidStatus() {
        assertThatThrownBy(() -> insert("AVAILABLE", STARTED, null, null, null, null))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_user_ticket_status");
    }

    @Test
    void shouldRejectRecordWithoutStartedAt() {
        assertThatThrownBy(() -> jdbc.update(
                "insert into user_ticket (user_id, ticket_id, status) values (?, ?, 'IN_PROGRESS')", userId, TICKET_ID))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void deletingTheUserShouldDeleteTheirRecords() {
        insert("IN_PROGRESS", STARTED, null, null, null, null);

        jdbc.update("delete from app_user where id = ?", userId);

        assertThat(count()).isZero();
    }

    @Test
    void deletingATicketThatHasRecordsShouldFail() {
        insert("IN_PROGRESS", STARTED, null, null, null, null);

        assertThatThrownBy(() -> jdbc.update("delete from ticket where id = ?", TICKET_ID))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(count()).isEqualTo(1);
    }

    private void insert(String status, String startedAt, String completedAt, String solutionUrl,
                        String ciStatus, String ciCheckedAt) {
        jdbc.update("""
                insert into user_ticket (user_id, ticket_id, status, started_at, completed_at, solution_url, ci_status, ci_checked_at)
                values (?, ?, ?, ?::timestamptz, ?::timestamptz, ?, ?, ?::timestamptz)
                """, userId, TICKET_ID, status, startedAt, completedAt, solutionUrl, ciStatus, ciCheckedAt);
    }

    private int count() {
        return jdbc.queryForObject("select count(*) from user_ticket where ticket_id = ?", Integer.class, TICKET_ID);
    }
}
