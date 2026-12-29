package io.github.obrenoxs.chamaodev.progress.repository;

import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import io.github.obrenoxs.chamaodev.progress.entity.UserTicket;
import io.github.obrenoxs.chamaodev.progress.enums.TicketStatus;
import io.github.obrenoxs.chamaodev.ticket.entity.Ticket;
import io.github.obrenoxs.chamaodev.ticket.enums.Difficulty;
import io.github.obrenoxs.chamaodev.ticket.enums.TicketType;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class UserTicketRepositoryIntegrationTest extends IntegrationTestBase {

    private long me;
    private long other;

    @Autowired
    private UserTicketRepository repository;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void seed() {
        cleanUp();
        me = insertUser(9_500_001L, "repo-me");
        other = insertUser(9_500_002L, "repo-other");

        jdbc.update("insert into tag (name) values ('jpa'), ('sql')");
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
        jdbc.update("delete from app_user where github_id in (9500001, 9500002)");
    }

    @Test
    void findByUserIdAndTicketId_shouldFindOnlyTheRecordOfThatUser() {
        insertUserTicket(me, 1, "IN_PROGRESS", "2026-01-01T10:00:00Z", null);

        assertThat(repository.findByUserIdAndTicketId(me, 1L)).isPresent();
        assertThat(repository.findByUserIdAndTicketId(other, 1L)).isEmpty();
        assertThat(repository.findByUserIdAndTicketId(me, 2L)).isEmpty();
        assertThat(repository.existsByUserIdAndTicketId(me, 1L)).isTrue();
        assertThat(repository.existsByUserIdAndTicketId(other, 1L)).isFalse();
    }

    @Test
    void findAvailable_shouldListOnlyActiveTicketsOfTheLevelOrderedById() {
        Page<Ticket> page = repository.findAvailable(me, Difficulty.EASY, PageRequest.of(0, 10));

        assertThat(page.getContent()).extracting(Ticket::getId).containsExactly(1L, 2L, 3L);
        assertThat(page.getTotalElements()).isEqualTo(3);
    }

    @Test
    void findAvailable_shouldHideWhatTheUserAlreadyStartedOrCompletedButNotWhatOthersDid() {
        insertUserTicket(me, 1, "IN_PROGRESS", "2026-01-01T10:00:00Z", null);
        insertUserTicket(me, 2, "COMPLETED", "2026-01-01T10:00:00Z", "2026-01-01T11:00:00Z");
        insertUserTicket(other, 3, "IN_PROGRESS", "2026-01-01T10:00:00Z", null);

        assertThat(repository.findAvailable(me, Difficulty.EASY, PageRequest.of(0, 10)).getContent())
                .extracting(Ticket::getId).containsExactly(3L);
        assertThat(repository.findAvailable(other, Difficulty.EASY, PageRequest.of(0, 10)).getContent())
                .extracting(Ticket::getId).containsExactly(1L, 2L);
    }

    @Test
    void findAvailableByType_shouldFilterByTypeAndCountCorrectly() {
        Page<Ticket> bugs = repository.findAvailableByType(me, Difficulty.EASY, TicketType.BUG, PageRequest.of(0, 10));
        Page<Ticket> features = repository.findAvailableByType(me, Difficulty.EASY, TicketType.FEATURE, PageRequest.of(0, 10));

        assertThat(bugs.getContent()).extracting(Ticket::getId).containsExactly(1L, 3L);
        assertThat(bugs.getTotalElements()).isEqualTo(2);
        assertThat(features.getContent()).extracting(Ticket::getId).containsExactly(2L);
    }

    @Test
    void findAvailable_shouldPaginate() {
        Page<Ticket> first = repository.findAvailable(me, Difficulty.EASY, PageRequest.of(0, 2));
        Page<Ticket> second = repository.findAvailable(me, Difficulty.EASY, PageRequest.of(1, 2));

        assertThat(first.getContent()).extracting(Ticket::getId).containsExactly(1L, 2L);
        assertThat(second.getContent()).extracting(Ticket::getId).containsExactly(3L);
        assertThat(first.getTotalElements()).isEqualTo(3);
        assertThat(first.getTotalPages()).isEqualTo(2);
    }

    @Test
    void listings_shouldOrderByStartedAtDescAndLoadTagsEagerly() {
        insertUserTicket(me, 1, "IN_PROGRESS", "2026-01-01T10:00:00Z", null);
        insertUserTicket(me, 2, "COMPLETED", "2026-01-03T10:00:00Z", "2026-01-03T11:00:00Z");
        insertUserTicket(me, 3, "IN_PROGRESS", "2026-01-02T10:00:00Z", null);
        insertUserTicket(other, 5, "IN_PROGRESS", "2026-01-05T10:00:00Z", null);

        List<UserTicket> all = repository.findAllByUser(me);

        assertThat(all).extracting(ut -> ut.getTicket().getId()).containsExactly(2L, 3L, 1L);
        UserTicket withTags = all.stream().filter(ut -> ut.getTicket().getId() == 1L).findFirst().orElseThrow();
        assertThat(Hibernate.isInitialized(withTags.getTicket().getTags())).isTrue();
        assertThat(withTags.getTicket().getTags()).hasSize(2);
        UserTicket withoutTags = all.stream().filter(ut -> ut.getTicket().getId() == 3L).findFirst().orElseThrow();
        assertThat(withoutTags.getTicket().getTags()).isEmpty();
    }

    @Test
    void listings_shouldFilterByStatusAndOrderCompletedByCompletionDate() {
        insertUserTicket(me, 1, "COMPLETED", "2026-01-01T10:00:00Z", "2026-01-10T10:00:00Z");
        insertUserTicket(me, 2, "COMPLETED", "2026-01-02T10:00:00Z", "2026-01-05T10:00:00Z");
        insertUserTicket(me, 3, "IN_PROGRESS", "2026-01-03T10:00:00Z", null);

        assertThat(repository.findByUserAndStatusOrderByCompletedAt(me, TicketStatus.COMPLETED))
                .extracting(ut -> ut.getTicket().getId()).containsExactly(1L, 2L);
        assertThat(repository.findByUserAndStatusOrderByStartedAt(me, TicketStatus.IN_PROGRESS))
                .extracting(ut -> ut.getTicket().getId()).containsExactly(3L);
        assertThat(repository.findAllByUser(other)).isEmpty();
    }

    @Test
    void completedSummaryQueries_shouldCountOnlyCompletedOfThatUserIncludingDeactivatedTickets() {
        insertUserTicket(me, 1, "COMPLETED", "2026-01-01T10:00:00Z", "2026-01-02T10:00:00Z");
        insertUserTicket(me, 2, "COMPLETED", "2026-01-01T10:00:00Z", "2026-01-03T10:00:00Z");
        insertUserTicket(me, 4, "COMPLETED", "2026-01-01T10:00:00Z", "2026-01-04T10:00:00Z");
        insertUserTicket(me, 3, "IN_PROGRESS", "2026-01-01T10:00:00Z", null);
        insertUserTicket(other, 5, "COMPLETED", "2026-01-01T10:00:00Z", "2026-01-02T10:00:00Z");

        assertThat(repository.countCompletedByDifficulty(me))
                .containsExactly(new DifficultyCount(Difficulty.EASY, 3));
        assertThat(repository.countCompletedByType(me))
                .containsExactlyInAnyOrder(new TypeCount(TicketType.BUG, 2), new TypeCount(TicketType.FEATURE, 1));
        assertThat(repository.countCompletedByDifficulty(other))
                .containsExactly(new DifficultyCount(Difficulty.HARD, 1));
    }

    @Test
    void completedSummaryQueries_shouldReturnNothingWhenTheUserCompletedNothing() {
        insertUserTicket(me, 1, "IN_PROGRESS", "2026-01-01T10:00:00Z", null);

        assertThat(repository.countCompletedByDifficulty(me)).isEmpty();
        assertThat(repository.countCompletedByType(me)).isEmpty();
    }

    @Test
    void history_shouldHaveOnlyCompletedOrderedByCompletionDescWithTagsAndKeepDeactivatedTickets() {
        insertUserTicket(me, 1, "COMPLETED", "2026-01-01T10:00:00Z", "2026-01-02T10:00:00Z");
        insertUserTicket(me, 4, "COMPLETED", "2026-01-01T10:00:00Z", "2026-01-05T10:00:00Z");
        insertUserTicket(me, 3, "IN_PROGRESS", "2026-01-01T10:00:00Z", null);

        List<UserTicket> history = repository.findByUserAndStatusOrderByCompletedAt(me, TicketStatus.COMPLETED);

        assertThat(history).extracting(ut -> ut.getTicket().getId()).containsExactly(4L, 1L);
        assertThat(history.get(1).getTicket().getTags()).hasSize(2);
    }

    private long insertUser(long githubId, String username) {
        return jdbc.queryForObject("insert into app_user (github_id, username) values (?, ?) returning id",
                Long.class, githubId, username);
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
