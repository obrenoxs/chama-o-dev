package io.github.obrenoxs.chamaodev.ticket.service;

import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import io.github.obrenoxs.chamaodev.shared.exception.BusinessException;
import io.github.obrenoxs.chamaodev.ticket.dto.PageResponse;
import io.github.obrenoxs.chamaodev.ticket.dto.TicketDetailResponse;
import io.github.obrenoxs.chamaodev.ticket.dto.TicketSummaryResponse;
import io.github.obrenoxs.chamaodev.ticket.enums.Difficulty;
import io.github.obrenoxs.chamaodev.ticket.enums.TicketType;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TicketCatalogIntegrationTest extends IntegrationTestBase {

    @Autowired
    private TicketService ticketService;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @BeforeEach
    void seedCatalog() {
        jdbc.update("DELETE FROM ticket_tag");
        jdbc.update("DELETE FROM ticket");
        jdbc.update("DELETE FROM tag");

        jdbc.update("INSERT INTO tag (name) VALUES ('jpa'), ('testes'), ('transacoes'), ('rest')");

        insertTicket(1, "BUG", "EASY", true);
        insertTicket(2, "FEATURE", "EASY", true);
        insertTicket(3, "BUG", "EASY", true);
        insertTicket(4, "BUG", "EASY", false);
        insertTicket(5, "FEATURE", "MEDIUM", true);
        insertTicket(6, "BUG", "HARD", true);

        link(1, "transacoes", "jpa", "testes");
        link(2, "rest");
        link(3, "jpa");
        link(4, "jpa");
        link(5, "rest", "testes");
        link(6, "transacoes");
    }

    private void insertTicket(long id, String type, String difficulty, boolean active) {
        jdbc.update("""
                INSERT INTO ticket (id, title, short_description, type, difficulty, template_repository_url, active)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """,
                id, "Chamado " + id, "Descricao " + id, type, difficulty, "https://github.com/exemplo/chamado-" + id, active);
    }

    private void link(long ticketId, String... tagNames) {
        for (String tagName : tagNames) {
            jdbc.update("INSERT INTO ticket_tag (ticket_id, tag_id) SELECT ?, id FROM tag WHERE name = ?",
                    ticketId, tagName);
        }
    }

    @Test
    void shouldReturnOnlyActiveTicketsOfTheRequestedDifficulty() {
        PageResponse<TicketSummaryResponse> easy = ticketService.list(Difficulty.EASY, null, 0, 10);

        assertThat(easy.content()).extracting(TicketSummaryResponse::id).containsExactly(1L, 2L, 3L);
        assertThat(easy.totalElements()).isEqualTo(3);
        assertThat(easy.content()).allMatch(ticket -> ticket.difficulty() == Difficulty.EASY);

        PageResponse<TicketSummaryResponse> hard = ticketService.list(Difficulty.HARD, null, 0, 10);

        assertThat(hard.content()).extracting(TicketSummaryResponse::id).containsExactly(6L);
    }

    @Test
    void shouldFilterByTypeWhenInformed() {
        PageResponse<TicketSummaryResponse> bugs = ticketService.list(Difficulty.EASY, TicketType.BUG, 0, 10);

        assertThat(bugs.content()).extracting(TicketSummaryResponse::id).containsExactly(1L, 3L);
        assertThat(bugs.content()).allMatch(ticket -> ticket.type() == TicketType.BUG);

        PageResponse<TicketSummaryResponse> features = ticketService.list(Difficulty.EASY, TicketType.FEATURE, 0, 10);

        assertThat(features.content()).extracting(TicketSummaryResponse::id).containsExactly(2L);
    }

    @Test
    void shouldPaginateInAscendingIdOrder() {
        PageResponse<TicketSummaryResponse> first = ticketService.list(Difficulty.EASY, null, 0, 2);
        PageResponse<TicketSummaryResponse> second = ticketService.list(Difficulty.EASY, null, 1, 2);

        assertThat(first.content()).extracting(TicketSummaryResponse::id).containsExactly(1L, 2L);
        assertThat(first.page()).isEqualTo(0);
        assertThat(first.size()).isEqualTo(2);
        assertThat(first.totalElements()).isEqualTo(3);
        assertThat(first.totalPages()).isEqualTo(2);
        assertThat(second.content()).extracting(TicketSummaryResponse::id).containsExactly(3L);
    }

    @Test
    void shouldReturnEmptyPageWhenNothingMatches() {
        PageResponse<TicketSummaryResponse> page = ticketService.list(Difficulty.HARD, TicketType.FEATURE, 0, 10);

        assertThat(page.content()).isEmpty();
        assertThat(page.totalElements()).isZero();
    }

    @Test
    void shouldReturnTagsInAlphabeticalOrder() {
        PageResponse<TicketSummaryResponse> page = ticketService.list(Difficulty.EASY, null, 0, 10);

        assertThat(page.content().get(0).tags()).containsExactly("jpa", "testes", "transacoes");
    }

    @Test
    void shouldLoadTagsInBatchWithoutNPlusOne() {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();

        ticketService.list(Difficulty.EASY, null, 0, 10);

        assertThat(statistics.getPrepareStatementCount()).isLessThanOrEqualTo(3);
    }

    @Test
    void shouldReturnDetailOfActiveTicket() {
        TicketDetailResponse detail = ticketService.get(1L);

        assertThat(detail.title()).isEqualTo("Chamado 1");
        assertThat(detail.templateRepositoryUrl()).isEqualTo("https://github.com/exemplo/chamado-1");
        assertThat(detail.tags()).containsExactly("jpa", "testes", "transacoes");
    }

    @Test
    void shouldTreatInactiveAndMissingTicketsAsNotFound() {
        assertThatThrownBy(() -> ticketService.get(4L))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(ex.getCode()).isEqualTo("TICKET_NOT_FOUND");
                });

        assertThatThrownBy(() -> ticketService.get(9999L))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo("TICKET_NOT_FOUND"));
    }
}