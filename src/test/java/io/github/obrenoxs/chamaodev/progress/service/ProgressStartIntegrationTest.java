package io.github.obrenoxs.chamaodev.progress.service;

import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import io.github.obrenoxs.chamaodev.progress.dto.UserTicketResponse;
import io.github.obrenoxs.chamaodev.progress.enums.TicketStatus;
import io.github.obrenoxs.chamaodev.shared.exception.BusinessException;
import io.github.obrenoxs.chamaodev.user.entity.User;
import io.github.obrenoxs.chamaodev.user.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProgressStartIntegrationTest extends IntegrationTestBase {

    private static final long GITHUB_ID = 9_600_001L;

    @Autowired
    private ProgressService progressService;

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
        user = userService.upsert(GITHUB_ID, "progress-start", "Progress", null);
        jdbc.update("insert into tag (name) values ('jpa')");
        insertTicket(1, true);
        insertTicket(2, false);
        jdbc.update("insert into ticket_tag (ticket_id, tag_id) select 1, id from tag");
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from user_ticket");
        jdbc.update("delete from ticket_tag");
        jdbc.update("delete from ticket");
        jdbc.update("delete from tag");
        jdbc.update("delete from app_user where github_id = ?", GITHUB_ID);
    }

    @Test
    void start_shouldPersistTheRecordInProgress() {
        UserTicketResponse response = progressService.start(user.getId(), 1L);

        assertThat(response.status()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(response.tags()).containsExactly("jpa");
        assertThat(jdbc.queryForObject(
                "select status from user_ticket where user_id = ? and ticket_id = 1", String.class, user.getId()))
                .isEqualTo("IN_PROGRESS");
        assertThat(jdbc.queryForObject("select version from user_ticket where user_id = ?", Long.class, user.getId()))
                .isZero();
    }

    @Test
    void start_shouldRejectStartingTwice() {
        progressService.start(user.getId(), 1L);

        assertThatThrownBy(() -> progressService.start(user.getId(), 1L))
                .isInstanceOfSatisfying(BusinessException.class, ex -> assertThat(ex.getCode()).isEqualTo("TICKET_ALREADY_STARTED"));
        assertThat(count()).isEqualTo(1);
    }

    @Test
    void start_shouldRejectInactiveAndUnknownTickets() {
        assertThatThrownBy(() -> progressService.start(user.getId(), 2L))
                .isInstanceOfSatisfying(BusinessException.class, ex -> assertThat(ex.getCode()).isEqualTo("TICKET_NOT_FOUND"));
        assertThatThrownBy(() -> progressService.start(user.getId(), 999L))
                .isInstanceOfSatisfying(BusinessException.class, ex -> assertThat(ex.getCode()).isEqualTo("TICKET_NOT_FOUND"));
        assertThat(count()).isZero();
    }

    @Test
    void start_shouldRejectAnAccountThatNoLongerExists() {
        assertThatThrownBy(() -> progressService.start(987_654_321L, 1L))
                .isInstanceOfSatisfying(BusinessException.class, ex -> assertThat(ex.getCode()).isEqualTo("INVALID_TOKEN"));
        assertThat(count()).isZero();
    }

    @Test
    void writer_shouldReportTheNamedConstraintWhenTheDatabaseRejectsADuplicate() {
        writer.start(user, 1L, Instant.now());

        assertThatThrownBy(() -> writer.start(user, 1L, Instant.now()))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasStackTraceContaining("uq_user_ticket_user_id_ticket_id");
        assertThat(count()).isEqualTo(1);
    }

    private int count() {
        return jdbc.queryForObject("select count(*) from user_ticket where user_id = ?", Integer.class, user.getId());
    }

    private void insertTicket(long id, boolean active) {
        jdbc.update("""
                insert into ticket (id, title, short_description, type, difficulty, template_repository_url, active)
                values (?, ?, 'desc', 'BUG', 'EASY', 'https://github.com/example/template', ?)
                """, id, "Ticket " + id, active);
    }
}
