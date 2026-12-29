package io.github.obrenoxs.chamaodev.progress.service;

import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import io.github.obrenoxs.chamaodev.progress.enums.CiStatus;
import io.github.obrenoxs.chamaodev.user.entity.User;
import io.github.obrenoxs.chamaodev.user.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserTicketWriterIntegrationTest extends IntegrationTestBase {

    private static final long GITHUB_ID = 9_800_001L;
    private static final String URL = "https://github.com/breno/chamado-001";

    @Autowired
    private UserTicketWriter writer;

    @Autowired
    private UserService userService;

    @Autowired
    private JdbcTemplate jdbc;

    private User user;

    @BeforeEach
    void seed() {
        cleanUp();
        user = userService.upsert(GITHUB_ID, "writer-test", "Writer", null);
        jdbc.update("""
                insert into ticket (id, title, short_description, type, difficulty, template_repository_url)
                values (1, 'T', 'd', 'BUG', 'EASY', 'https://github.com/example/template')
                """);
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from user_ticket");
        jdbc.update("delete from ticket_tag");
        jdbc.update("delete from ticket");
        jdbc.update("delete from app_user where github_id = ?", GITHUB_ID);
    }

    @Test
    void complete_shouldPersistEverythingAndBumpTheVersion() {
        writer.start(user, 1L, Instant.parse("2026-01-01T10:00:00Z"));

        writer.complete(user.getId(), 1L, URL, CiStatus.PASSING, Instant.parse("2026-01-01T12:00:00Z"));

        Map<String, Object> row = jdbc.queryForMap("select * from user_ticket where user_id = ?", user.getId());
        assertThat(row.get("status")).isEqualTo("COMPLETED");
        assertThat(row.get("solution_url")).isEqualTo(URL);
        assertThat(row.get("ci_status")).isEqualTo("PASSING");
        assertThat(row.get("completed_at")).isNotNull();
        assertThat(row.get("ci_checked_at")).isNotNull();
        assertThat(row.get("version")).isEqualTo(1L);
    }

    @Test
    void complete_shouldRefuseToCompleteTwiceAndKeepTheFirstResult() {
        writer.start(user, 1L, Instant.parse("2026-01-01T10:00:00Z"));
        writer.complete(user.getId(), 1L, URL, CiStatus.PASSING, Instant.parse("2026-01-01T12:00:00Z"));

        assertThatThrownBy(() -> writer.complete(user.getId(), 1L, "https://github.com/breno/outro", CiStatus.FAILING,
                Instant.parse("2026-01-02T12:00:00Z")))
                .isInstanceOf(UserTicketStateChangedException.class);

        Map<String, Object> row = jdbc.queryForMap("select * from user_ticket where user_id = ?", user.getId());
        assertThat(row.get("solution_url")).isEqualTo(URL);
        assertThat(row.get("ci_status")).isEqualTo("PASSING");
        assertThat(row.get("version")).isEqualTo(1L);
    }

    @Test
    void complete_shouldRefuseWhenThereIsNoRecord() {
        assertThatThrownBy(() -> writer.complete(user.getId(), 1L, URL, CiStatus.PASSING, Instant.now()))
                .isInstanceOf(UserTicketStateChangedException.class);
    }

    @Test
    void updateSolution_shouldChangeLinkAndCompletionDateKeepingTheStartDate() {
        writer.start(user, 1L, Instant.parse("2026-01-01T10:00:00Z"));
        writer.complete(user.getId(), 1L, URL, CiStatus.FAILING, Instant.parse("2026-01-01T12:00:00Z"));

        writer.updateSolution(user.getId(), 1L, "https://github.com/breno/v2", CiStatus.PASSING,
                Instant.parse("2026-01-03T09:00:00Z"));

        Map<String, Object> row = jdbc.queryForMap("select * from user_ticket where user_id = ?", user.getId());
        assertThat(row.get("solution_url")).isEqualTo("https://github.com/breno/v2");
        assertThat(row.get("ci_status")).isEqualTo("PASSING");
        assertThat(instantOf(row, "started_at")).isEqualTo(Instant.parse("2026-01-01T10:00:00Z"));
        assertThat(instantOf(row, "completed_at")).isEqualTo(Instant.parse("2026-01-03T09:00:00Z"));
        assertThat(row.get("version")).isEqualTo(2L);
    }

    @Test
    void updateSolution_shouldRefuseARecordThatIsStillInProgress() {
        writer.start(user, 1L, Instant.parse("2026-01-01T10:00:00Z"));

        assertThatThrownBy(() -> writer.updateSolution(user.getId(), 1L, URL, CiStatus.PASSING, Instant.now()))
                .isInstanceOf(UserTicketStateChangedException.class);
        assertThat(jdbc.queryForObject("select status from user_ticket where user_id = ?", String.class, user.getId()))
                .isEqualTo("IN_PROGRESS");
    }

    @Test
    void refreshCi_shouldOnlyChangeTheCiFields() {
        writer.start(user, 1L, Instant.parse("2026-01-01T10:00:00Z"));
        writer.complete(user.getId(), 1L, URL, CiStatus.UNAVAILABLE, Instant.parse("2026-01-01T12:00:00Z"));

        writer.refreshCi(user.getId(), 1L, CiStatus.PASSING, Instant.parse("2026-01-01T13:00:00Z"));

        Map<String, Object> row = jdbc.queryForMap("select * from user_ticket where user_id = ?", user.getId());
        assertThat(row.get("ci_status")).isEqualTo("PASSING");
        assertThat(instantOf(row, "ci_checked_at")).isEqualTo(Instant.parse("2026-01-01T13:00:00Z"));
        assertThat(instantOf(row, "completed_at")).isEqualTo(Instant.parse("2026-01-01T12:00:00Z"));
        assertThat(row.get("solution_url")).isEqualTo(URL);
        assertThat(row.get("version")).isEqualTo(2L);
    }

    @Test
    void refreshCi_shouldRefuseARecordThatIsStillInProgress() {
        writer.start(user, 1L, Instant.parse("2026-01-01T10:00:00Z"));

        assertThatThrownBy(() -> writer.refreshCi(user.getId(), 1L, CiStatus.PASSING, Instant.now()))
                .isInstanceOf(UserTicketStateChangedException.class);
    }

    private static Instant instantOf(Map<String, Object> row, String column) {
        return ((java.sql.Timestamp) row.get(column)).toInstant();
    }
}
