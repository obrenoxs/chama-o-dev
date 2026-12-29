package io.github.obrenoxs.chamaodev.progress.controller;

import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import io.github.obrenoxs.chamaodev.authentication.service.JwtService;
import io.github.obrenoxs.chamaodev.github.service.GitHubService;
import io.github.obrenoxs.chamaodev.user.entity.User;
import io.github.obrenoxs.chamaodev.user.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProgressControllerIntegrationTest extends IntegrationTestBase {

    private static final long GITHUB_ID = 9_810_001L;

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
        User user = userService.upsert(GITHUB_ID, "ctl-test", "Ctl", null);
        token = "Bearer " + jwtService.generateAccessToken(user.getId(), user.getUsername());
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

    @ParameterizedTest
    @ValueSource(strings = {"GET /api/me/tickets", "GET /api/me/tickets/available?difficulty=EASY",
            "POST /api/me/tickets/1/start", "POST /api/me/tickets/1/complete", "PUT /api/me/tickets/1/solution",
            "POST /api/me/tickets/1/ci/refresh"})
    void everyRoute_shouldAnswer401WithoutToken(String route) throws Exception {
        String[] parts = route.split(" ");
        var builder = switch (parts[0]) {
            case "GET" -> get(parts[1]);
            case "POST" -> post(parts[1]);
            default -> put(parts[1]);
        };
        mockMvc.perform(builder.contentType(MediaType.APPLICATION_JSON).content("{\"solutionUrl\":\"https://github.com/a/b\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void available_shouldNotBeConfusedWithAPathVariable() throws Exception {
        mockMvc.perform(get("/api/me/tickets/available?difficulty=EASY").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1));
    }

    @Test
    void available_shouldAnswer400ForMissingOrInvalidParameters() throws Exception {
        mockMvc.perform(get("/api/me/tickets/available").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/me/tickets/available?difficulty=XYZ").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/me/tickets/available?difficulty=EASY&size=51").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/me/tickets/available?difficulty=EASY&page=-1").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void start_shouldAnswer201AndThenListInMine() throws Exception {
        mockMvc.perform(post("/api/me/tickets/1/start").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        mockMvc.perform(get("/api/me/tickets?status=IN_PROGRESS").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ticketId").value(1));
        mockMvc.perform(get("/api/me/tickets?status=INVALID").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void complete_shouldAnswer400ForBlankOrMissingOrMalformedBodyWithoutCallingGitHub() throws Exception {
        mockMvc.perform(post("/api/me/tickets/1/start").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isCreated());
        for (String body : new String[]{"{\"solutionUrl\":\"  \"}", "{}", "not json"}) {
            mockMvc.perform(post("/api/me/tickets/1/complete").header(HttpHeaders.AUTHORIZATION, token)
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(gitHubService);
    }

    @Test
    void complete_shouldAnswer422ForHostileLinksWithoutCallingGitHub() throws Exception {
        mockMvc.perform(post("/api/me/tickets/1/start").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isCreated());
        for (String url : new String[]{"http://github.com/a/b", "https://evil.com/a/b", "https://github.com/a/b/pull/3"}) {
            mockMvc.perform(post("/api/me/tickets/1/complete").header(HttpHeaders.AUTHORIZATION, token)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"solutionUrl\":\"" + url + "\"}"))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.code").value("INVALID_REPOSITORY_URL"));
        }
        verifyNoInteractions(gitHubService);
    }

    @Test
    void routes_shouldAnswer404ForATicketTheUserNeverStarted() throws Exception {
        mockMvc.perform(post("/api/me/tickets/1/complete").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"solutionUrl\":\"https://github.com/a/b\"}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/me/tickets/1/ci/refresh").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TICKET_NOT_FOUND"));
    }
}
