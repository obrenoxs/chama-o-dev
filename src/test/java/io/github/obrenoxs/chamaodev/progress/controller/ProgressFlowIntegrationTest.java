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

import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProgressFlowIntegrationTest extends IntegrationTestBase {

    private static final long GITHUB_ID_A = 9_820_001L;
    private static final long GITHUB_ID_B = 9_820_002L;
    private static final String SOLUTION = "https://github.com/breno/solution";
    private static final String BODY = "{\"solutionUrl\":\"" + SOLUTION + "\"}";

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

    private User userA;
    private String tokenA;
    private String tokenB;

    @BeforeEach
    void seed() {
        cleanUp();
        userA = userService.upsert(GITHUB_ID_A, "flow-a", "A", null);
        User userB = userService.upsert(GITHUB_ID_B, "flow-b", "B", null);
        tokenA = bearer(userA);
        tokenB = bearer(userB);
        jdbc.update("""
                insert into ticket (id, title, short_description, type, difficulty, template_repository_url)
                values (1, 'T', 'd', 'BUG', 'EASY', 'https://github.com/example/template')
                """);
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
        jdbc.update("delete from app_user where github_id in (?, ?)", GITHUB_ID_A, GITHUB_ID_B);
    }

    @Test
    void fullFlow_shouldStartCompleteEditAndRefreshTheCi() throws Exception {
        mockMvc.perform(post("/api/me/tickets/1/start").header(HttpHeaders.AUTHORIZATION, tokenA))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/api/me/tickets/available?difficulty=EASY").header(HttpHeaders.AUTHORIZATION, tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());

        mockMvc.perform(post("/api/me/tickets/1/complete").header(HttpHeaders.AUTHORIZATION, tokenA)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.ciStatus").value("PASSING"))
                .andExpect(jsonPath("$.solutionUrl").value(SOLUTION));

        mockMvc.perform(put("/api/me/tickets/1/solution").header(HttpHeaders.AUTHORIZATION, tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"solutionUrl\":\"https://github.com/breno/solution.git\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solutionUrl").value(SOLUTION));

        mockMvc.perform(post("/api/me/tickets/1/ci/refresh").header(HttpHeaders.AUTHORIZATION, tokenA))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("CI_REFRESH_TOO_SOON"));

        jdbc.update("update user_ticket set ci_checked_at = ci_checked_at - interval '5 minutes'");
        mockMvc.perform(post("/api/me/tickets/1/ci/refresh").header(HttpHeaders.AUTHORIZATION, tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ciStatus").value("PASSING"));
        mockMvc.perform(post("/api/me/tickets/1/ci/refresh").header(HttpHeaders.AUTHORIZATION, tokenA))
                .andExpect(status().isTooManyRequests());

        mockMvc.perform(get("/api/me/tickets?status=COMPLETED").header(HttpHeaders.AUTHORIZATION, tokenA))
                .andExpect(jsonPath("$[0].ticketId").value(1));
    }

    @Test
    void complete_shouldNotAllowCompletingTwice() throws Exception {
        mockMvc.perform(post("/api/me/tickets/1/start").header(HttpHeaders.AUTHORIZATION, tokenA));
        mockMvc.perform(post("/api/me/tickets/1/complete").header(HttpHeaders.AUTHORIZATION, tokenA)
                .contentType(MediaType.APPLICATION_JSON).content(BODY)).andExpect(status().isOk());

        mockMvc.perform(post("/api/me/tickets/1/complete").header(HttpHeaders.AUTHORIZATION, tokenA)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TICKET_NOT_IN_PROGRESS"));
    }

    @Test
    void rejectedLink_shouldKeepTheRecordInProgress() throws Exception {
        when(gitHubService.getRepository(any()))
                .thenReturn(new GitHubRepositoryInfo("breno/solution", true, "main", "example/template", false));
        mockMvc.perform(post("/api/me/tickets/1/start").header(HttpHeaders.AUTHORIZATION, tokenA));

        mockMvc.perform(post("/api/me/tickets/1/complete").header(HttpHeaders.AUTHORIZATION, tokenA)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("REPOSITORY_NOT_FOUND_OR_PRIVATE"));

        assertThat(jdbc.queryForObject("select status from user_ticket", String.class)).isEqualTo("IN_PROGRESS");
    }

    @Test
    void userB_shouldNeitherSeeNorAlterTheRecordOfUserA() throws Exception {
        mockMvc.perform(post("/api/me/tickets/1/start").header(HttpHeaders.AUTHORIZATION, tokenA));

        mockMvc.perform(get("/api/me/tickets").header(HttpHeaders.AUTHORIZATION, tokenB))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        mockMvc.perform(get("/api/me/tickets/available?difficulty=EASY").header(HttpHeaders.AUTHORIZATION, tokenB))
                .andExpect(jsonPath("$.content[0].id").value(1));
        mockMvc.perform(post("/api/me/tickets/1/complete").header(HttpHeaders.AUTHORIZATION, tokenB)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isNotFound());
        mockMvc.perform(put("/api/me/tickets/1/solution").header(HttpHeaders.AUTHORIZATION, tokenB)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/me/tickets/1/ci/refresh").header(HttpHeaders.AUTHORIZATION, tokenB))
                .andExpect(status().isNotFound());

        assertThat(jdbc.queryForObject("select status from user_ticket where user_id = ?", String.class, userA.getId()))
                .isEqualTo("IN_PROGRESS");
        assertThat(jdbc.queryForObject("select count(*) from user_ticket", Integer.class)).isEqualTo(1);
    }

    @Test
    void hostileLinks_shouldNeverReachGitHub() throws Exception {
        mockMvc.perform(post("/api/me/tickets/1/start").header(HttpHeaders.AUTHORIZATION, tokenA));
        for (String url : new String[]{"https://github.com/a/b/pull/3", "http://github.com/a/b", "https://evil.com/a/b"}) {
            mockMvc.perform(post("/api/me/tickets/1/complete").header(HttpHeaders.AUTHORIZATION, tokenA)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"solutionUrl\":\"" + url + "\"}"))
                    .andExpect(status().isUnprocessableEntity());
        }
        org.mockito.Mockito.verify(gitHubService, org.mockito.Mockito.never()).getRepository(any());
    }

    @Test
    void twoSimultaneousStarts_shouldProduceOneCreatedOneConflictAndOneRow() throws Exception {
        List<Integer> statuses = runInParallel(2, () ->
                mockMvc.perform(post("/api/me/tickets/1/start").header(HttpHeaders.AUTHORIZATION, tokenA))
                        .andReturn().getResponse().getStatus());

        assertThat(statuses).containsExactlyInAnyOrder(201, 409);
        assertThat(jdbc.queryForObject("select count(*) from user_ticket", Integer.class)).isEqualTo(1);
    }

    @Test
    void twoSimultaneousCompletions_shouldProduceOneOkOneConflictAndOneCompletion() throws Exception {
        mockMvc.perform(post("/api/me/tickets/1/start").header(HttpHeaders.AUTHORIZATION, tokenA))
                .andExpect(status().isCreated());
        CyclicBarrier bothPassedTheStateCheck = new CyclicBarrier(2);
        when(gitHubService.getRepository(any())).thenAnswer(invocation -> {
            bothPassedTheStateCheck.await(10, TimeUnit.SECONDS);
            return new GitHubRepositoryInfo("breno/solution", false, "main", "example/template", false);
        });

        List<Integer> statuses = runInParallel(2, () ->
                mockMvc.perform(post("/api/me/tickets/1/complete").header(HttpHeaders.AUTHORIZATION, tokenA)
                                .contentType(MediaType.APPLICATION_JSON).content(BODY))
                        .andReturn().getResponse().getStatus());

        assertThat(statuses).containsExactlyInAnyOrder(200, 409);
        assertThat(jdbc.queryForObject("select count(*) from user_ticket where status = 'COMPLETED'", Integer.class))
                .isEqualTo(1);
        assertThat(jdbc.queryForObject("select version from user_ticket", Long.class)).isEqualTo(1L);
    }

    private String bearer(User user) {
        return "Bearer " + jwtService.generateAccessToken(user.getId(), user.getUsername());
    }

    private List<Integer> runInParallel(int threads, Callable<Integer> action) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            CyclicBarrier start = new CyclicBarrier(threads);
            List<Future<Integer>> futures = new java.util.ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    start.await(10, TimeUnit.SECONDS);
                    return action.call();
                }));
            }
            List<Integer> results = new java.util.ArrayList<>();
            for (Future<Integer> future : futures) {
                results.add(future.get(30, TimeUnit.SECONDS));
            }
            return results;
        } finally {
            pool.shutdownNow();
        }
    }
}
