package io.github.obrenoxs.chamaodev.progress.controller;

import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import io.github.obrenoxs.chamaodev.authentication.service.JwtService;
import io.github.obrenoxs.chamaodev.github.dto.GitHubRepositoryInfo;
import io.github.obrenoxs.chamaodev.github.dto.GitHubWorkflowRun;
import io.github.obrenoxs.chamaodev.github.service.GitHubService;
import io.github.obrenoxs.chamaodev.user.entity.User;
import io.github.obrenoxs.chamaodev.user.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProgressRulesIntegrationTest extends IntegrationTestBase {

    private static final long GITHUB_ID = 9_880_001L;
    private static final String BODY = "{\"solutionUrl\":\"https://github.com/breno/solution\"}";
    private static final String UTC_INSTANT = "\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?Z";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserService userService;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private JdbcTemplate jdbc;

    @MockitoBean
    private GitHubService gitHubService;

    private String token;

    @BeforeEach
    void seed() {
        cleanUp();
        User user = userService.upsert(GITHUB_ID, "rules-user", "Rules", null);
        token = "Bearer " + jwtService.generateAccessToken(user.getId(), user.getUsername());
        for (int id = 1; id <= 3; id++) {
            jdbc.update("""
                    insert into ticket (id, title, short_description, type, difficulty, template_repository_url)
                    values (?, 'T', 'd', 'BUG', 'EASY', 'https://github.com/example/template')
                    """, id);
        }
        when(gitHubService.getRepository(any()))
                .thenReturn(new GitHubRepositoryInfo("breno/solution", false, "main", "example/template", false));
        when(gitHubService.getLatestCompletedRun(any(), eq("main")))
                .thenReturn(Optional.of(new GitHubWorkflowRun("completed", "success")));
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from user_ticket");
        jdbc.update("delete from ticket_tag");
        jdbc.update("delete from ticket");
        jdbc.update("delete from app_user where github_id = ?", GITHUB_ID);
    }

    private void start(long ticketId) throws Exception {
        mockMvc.perform(post("/api/me/tickets/" + ticketId + "/start").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isCreated());
    }

    private void complete(long ticketId) throws Exception {
        mockMvc.perform(post("/api/me/tickets/" + ticketId + "/complete").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk());
    }

    @Test
    void rn15_thereIsNoLimitOfTicketsInProgressAtTheSameTime() throws Exception {
        start(1);
        start(2);
        start(3);

        mockMvc.perform(get("/api/me/tickets?status=IN_PROGRESS").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void rn17_aCompletedTicketCannotBeReopenedOrDoneAgain() throws Exception {
        start(1);
        complete(1);

        mockMvc.perform(post("/api/me/tickets/1/start").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TICKET_ALREADY_STARTED"));
        mockMvc.perform(post("/api/me/tickets/1/complete").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TICKET_NOT_IN_PROGRESS"));

        assertThat(jdbc.queryForObject("select status from user_ticket where ticket_id = 1", String.class))
                .isEqualTo("COMPLETED");
        assertThat(jdbc.queryForObject("select count(*) from user_ticket", Integer.class)).isEqualTo(1);
    }

    @Test
    void rn18_thereIsNoWayToGiveUpATicket() throws Exception {
        start(1);

        for (var request : new org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder[]{
                delete("/api/me/tickets/1"), delete("/api/me/tickets/1/start"),
                post("/api/me/tickets/1/abandon"), post("/api/me/tickets/1/cancel"),
                post("/api/me/tickets/1/give-up"), patch("/api/me/tickets/1"),
                put("/api/me/tickets/1/status")}) {
            int status = mockMvc.perform(request.header(HttpHeaders.AUTHORIZATION, token)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"AVAILABLE\"}"))
                    .andReturn().getResponse().getStatus();
            assertThat(status).as(request.toString()).isBetween(400, 499);
        }

        assertThat(jdbc.queryForObject("select status from user_ticket where ticket_id = 1", String.class))
                .isEqualTo("IN_PROGRESS");
    }

    @Test
    void rn19_rn20_editingTheSolutionLinkRejectsBadBodiesAndHostileLinksWithoutCallingGitHub() throws Exception {
        start(1);
        complete(1);
        clearInvocations(gitHubService);

        for (String body : new String[]{"{\"solutionUrl\":\"  \"}", "{}", "not json"}) {
            mockMvc.perform(put("/api/me/tickets/1/solution").header(HttpHeaders.AUTHORIZATION, token)
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        for (String url : new String[]{"http://github.com/a/b", "https://evil.com/a/b", "https://github.com/a/b/pull/3"}) {
            mockMvc.perform(put("/api/me/tickets/1/solution").header(HttpHeaders.AUTHORIZATION, token)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"solutionUrl\":\"" + url + "\"}"))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.code").value("INVALID_REPOSITORY_URL"));
        }

        verifyNoInteractions(gitHubService);
        assertThat(jdbc.queryForObject("select solution_url from user_ticket where ticket_id = 1", String.class))
                .isEqualTo("https://github.com/breno/solution");
    }

    @Test
    void rn39_everyDateInTheApiIsInUtc() throws Exception {
        start(1);
        complete(1);

        mockMvc.perform(get("/api/me/tickets").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].startedAt").value(matchesPattern(UTC_INSTANT)))
                .andExpect(jsonPath("$[0].completedAt").value(matchesPattern(UTC_INSTANT)))
                .andExpect(jsonPath("$[0].ciCheckedAt").value(matchesPattern(UTC_INSTANT)));
        mockMvc.perform(get("/api/profiles/rules-user"))
                .andExpect(jsonPath("$.history[0].startedAt").value(matchesPattern(UTC_INSTANT)))
                .andExpect(jsonPath("$.history[0].completedAt").value(matchesPattern(UTC_INSTANT)));
    }
}
