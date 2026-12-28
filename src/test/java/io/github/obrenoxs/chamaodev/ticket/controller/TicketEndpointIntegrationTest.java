package io.github.obrenoxs.chamaodev.ticket.controller;

import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TicketEndpointsIntegrationTest extends IntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void seed() {
        jdbc.update("DELETE FROM ticket_tag");
        jdbc.update("DELETE FROM ticket");
        jdbc.update("DELETE FROM tag");

        jdbc.update("INSERT INTO tag (name) VALUES ('jpa'), ('transacoes')");
        jdbc.update("""
                INSERT INTO ticket (id, title, short_description, type, difficulty, template_repository_url, active)
                VALUES (1, 'Estorno', 'Descricao 1', 'BUG', 'EASY', 'https://github.com/exemplo/chamado-1', TRUE),
                       (2, 'Desativado', 'Descricao 2', 'BUG', 'EASY', 'https://github.com/exemplo/chamado-2', FALSE)
                """);
        jdbc.update("INSERT INTO ticket_tag (ticket_id, tag_id) SELECT 1, id FROM tag");
    }

    @Test
    void shouldListCatalogWithoutLogin() throws Exception {
        mockMvc.perform(get("/api/tickets").param("difficulty", "EASY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Estorno"))
                .andExpect(jsonPath("$.content[0].tags[0]").value("jpa"))
                .andExpect(jsonPath("$.content[0].tags[1]").value("transacoes"))
                .andExpect(jsonPath("$.content[0].active").doesNotExist())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void shouldReturnDetailWithoutLogin() throws Exception {
        mockMvc.perform(get("/api/tickets/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Estorno"))
                .andExpect(jsonPath("$.templateRepositoryUrl").value("https://github.com/exemplo/chamado-1"))
                .andExpect(jsonPath("$.tags", hasSize(2)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"2", "9999"})
    void shouldReturnNotFoundForInactiveOrMissingTicket(String id) throws Exception {
        mockMvc.perform(get("/api/tickets/" + id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("TICKET_NOT_FOUND"))
                .andExpect(jsonPath("$.path").value("/api/tickets/" + id));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "difficulty=XYZ",
            "difficulty=EASY&size=51",
            "difficulty=EASY&size=0",
            "difficulty=EASY&page=-1"
    })
    void shouldReturnBadRequestForInvalidParameters(String query) throws Exception {
        mockMvc.perform(get("/api/tickets?" + query))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/tickets"));
    }

    @Test
    void shouldKeepOtherRoutesClosedForNow() throws Exception {
        mockMvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized());
    }
}