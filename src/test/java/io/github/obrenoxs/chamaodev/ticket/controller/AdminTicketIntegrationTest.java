package io.github.obrenoxs.chamaodev.ticket.controller;

import com.jayway.jsonpath.JsonPath;
import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import io.github.obrenoxs.chamaodev.authentication.service.JwtService;
import io.github.obrenoxs.chamaodev.authentication.service.RefreshTokenService;
import io.github.obrenoxs.chamaodev.github.dto.GitHubRepositoryInfo;
import io.github.obrenoxs.chamaodev.github.dto.GitHubWorkflowRun;
import io.github.obrenoxs.chamaodev.github.service.GitHubService;
import io.github.obrenoxs.chamaodev.user.entity.User;
import io.github.obrenoxs.chamaodev.user.service.UserService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdminTicketIntegrationTest extends IntegrationTestBase {

    private static final long MAINTAINER_GITHUB_ID = 999_000_001L;
    private static final long USER_GITHUB_ID = 9_860_001L;
    private static final long OTHER_GITHUB_ID = 9_860_002L;
    private static final String TEMPLATE = "https://github.com/example/template";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserService userService;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private RefreshTokenService refreshTokenService;
    @Autowired
    private JdbcTemplate jdbc;

    @MockitoBean
    private GitHubService gitHubService;

    private User maintainer;
    private User regular;
    private User other;
    private String maintainerToken;
    private String regularToken;

    @BeforeEach
    void seed() {
        cleanUp();
        maintainer = userService.upsert(MAINTAINER_GITHUB_ID, "adm-maint", "Maint", null);
        regular = userService.upsert(USER_GITHUB_ID, "adm-user", "User", null);
        other = userService.upsert(OTHER_GITHUB_ID, "adm-other", "Other", null);
        maintainerToken = tokenFromRealRefresh(maintainer);
        regularToken = tokenFromRealRefresh(regular);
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
        jdbc.update("delete from tag");
        jdbc.update("delete from app_user where github_id in (?, ?, ?)", MAINTAINER_GITHUB_ID, USER_GITHUB_ID, OTHER_GITHUB_ID);
    }

    @Test
    void adminRoutes_shouldAnswer401WithoutToken() throws Exception {
        mockMvc.perform(post("/api/admin/tickets").contentType(MediaType.APPLICATION_JSON).content(body(500, "T")))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(patch("/api/admin/tickets/1/active").contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isUnauthorized());
        assertThat(ticketCount()).isZero();
    }

    @Test
    void adminRoutes_shouldAnswer403WithJsonForARegularUserAndChangeNothing() throws Exception {
        insertTicket(1, true);

        mockMvc.perform(post("/api/admin/tickets").header(HttpHeaders.AUTHORIZATION, regularToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body(500, "T")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mockMvc.perform(patch("/api/admin/tickets/1/active").header(HttpHeaders.AUTHORIZATION, regularToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        assertThat(ticketCount()).isEqualTo(1);
        assertThat(isActive(1)).isTrue();
    }

    @Test
    void roles_shouldComeFromTheRefreshOnlyForGithubIdsInTheConfiguredList() throws Exception {
        assertThat(rolesOf(maintainerToken)).containsExactly("MAINTAINER");
        assertThat(rolesOf(regularToken)).isEmpty();
    }

    @Test
    void aTokenWithRolesAddedAfterSigningMustBeRejected() throws Exception {
        String[] parts = regularToken.substring("Bearer ".length()).split("\\.");
        String payload = new String(java.util.Base64.getUrlDecoder().decode(parts[1]));
        String forged = payload.replace("\"roles\":[]", "\"roles\":[\"MAINTAINER\"]");
        assertThat(forged).isNotEqualTo(payload);
        String forgedToken = parts[0] + "." + java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(forged.getBytes())
                + "." + parts[2];

        mockMvc.perform(post("/api/admin/tickets").header(HttpHeaders.AUTHORIZATION, "Bearer " + forgedToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body(500, "T")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
        assertThat(ticketCount()).isZero();
    }

    @Test
    void create_shouldAnswer201AddTheTicketToTheCatalogAndCreateOnlyNewTags() throws Exception {
        jdbc.update("insert into tag (name) values ('adm-jpa')");

        mockMvc.perform(post("/api/admin/tickets").header(HttpHeaders.AUTHORIZATION, maintainerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(500, "Novo chamado", "\"adm-jpa\",\"adm-novo\",\"adm-jpa\"")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(500))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.tags[0]").value("adm-jpa"))
                .andExpect(jsonPath("$.tags[1]").value("adm-novo"))
                .andExpect(jsonPath("$.tags.length()").value(2));

        mockMvc.perform(get("/api/tickets/500"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Novo chamado"))
                .andExpect(jsonPath("$.templateRepositoryUrl").value(TEMPLATE));
        mockMvc.perform(get("/api/tickets?difficulty=EASY"))
                .andExpect(jsonPath("$.content[0].id").value(500));
        assertThat(jdbc.queryForObject("select count(*) from tag", Integer.class)).isEqualTo(2);
    }

    @Test
    void create_shouldAnswer409ForARepeatedIdAndNeverOverwriteTheOriginal() throws Exception {
        mockMvc.perform(post("/api/admin/tickets").header(HttpHeaders.AUTHORIZATION, maintainerToken)
                .contentType(MediaType.APPLICATION_JSON).content(body(500, "Original"))).andExpect(status().isCreated());

        mockMvc.perform(post("/api/admin/tickets").header(HttpHeaders.AUTHORIZATION, maintainerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body(500, "Impostor")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TICKET_ALREADY_EXISTS"));

        assertThat(jdbc.queryForObject("select title from ticket where id = 500", String.class)).isEqualTo("Original");
        assertThat(ticketCount()).isEqualTo(1);
    }

    @Test
    void create_shouldAnswer400ForInvalidBodiesAndCreateNothing() throws Exception {
        String valid = body(500, "T");
        String[] invalid = {
                valid.replace("https://github.com/example/template", "http://github.com/example/template"),
                valid.replace("https://github.com/example/template", "https://evil.com/example/template"),
                valid.replace("https://github.com/example/template", "https://github.com/example/template/tree/main"),
                valid.replace("https://github.com/example/template", "https://github.com.evil.com/a/b"),
                body(500, "T", "\"Maiuscula\""),
                body(500, "T", "\"com espaco\""),
                body(500, "T", "\"\""),
                body(500, "T", "\"" + "a".repeat(51) + "\""),
                body(500, "T", "\"a\",\"b\",\"c\",\"d\",\"e\",\"f\",\"g\",\"h\",\"i\",\"j\",\"k\""),
                body(0, "T"),
                body(-1, "T"),
                body(500, " "),
                body(500, "x".repeat(151)),
                valid.replace("\"BUG\"", "\"OUTRO\""),
                valid.replace("\"EASY\"", "\"IMPOSSIVEL\""),
                valid.replace("\"id\":500,", ""),
                "{}",
                "not json"
        };
        for (String payload : invalid) {
            mockMvc.perform(post("/api/admin/tickets").header(HttpHeaders.AUTHORIZATION, maintainerToken)
                            .contentType(MediaType.APPLICATION_JSON).content(payload))
                    .andExpect(status().isBadRequest());
        }
        assertThat(ticketCount()).isZero();
        assertThat(jdbc.queryForObject("select count(*) from tag", Integer.class)).isZero();
    }

    @Test
    void create_shouldProduceOneCreatedAndOneConflictWhenTwoMaintainersUseTheSameIdAtOnce() throws Exception {
        List<Integer> statuses = runInParallel(2, () ->
                mockMvc.perform(post("/api/admin/tickets").header(HttpHeaders.AUTHORIZATION, maintainerToken)
                                .contentType(MediaType.APPLICATION_JSON).content(body(500, "Corrida", "\"adm-corrida\"")))
                        .andReturn().getResponse().getStatus());

        assertThat(statuses).containsExactlyInAnyOrder(201, 409);
        assertThat(ticketCount()).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from tag where name = 'adm-corrida'", Integer.class)).isEqualTo(1);
    }

    @Test
    void deactivate_shouldHideFromCatalogAndAvailableAndBlockNewStarts() throws Exception {
        createViaApi(500);
        mockMvc.perform(get("/api/me/tickets/available?difficulty=EASY").header(HttpHeaders.AUTHORIZATION, regularToken))
                .andExpect(jsonPath("$.content[0].id").value(500));

        mockMvc.perform(patch("/api/admin/tickets/500/active").header(HttpHeaders.AUTHORIZATION, maintainerToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(get("/api/tickets?difficulty=EASY")).andExpect(jsonPath("$.content").isEmpty());
        mockMvc.perform(get("/api/tickets/500")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/me/tickets/available?difficulty=EASY").header(HttpHeaders.AUTHORIZATION, regularToken))
                .andExpect(jsonPath("$.content").isEmpty());
        mockMvc.perform(post("/api/me/tickets/500/start").header(HttpHeaders.AUTHORIZATION, regularToken))
                .andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("select count(*) from user_ticket", Integer.class)).isZero();
    }

    @Test
    void deactivate_shouldKeepTheTicketInTheHistoryOfWhoCompletedItAndLetWhoStartedItFinish() throws Exception {
        createViaApi(500);
        createViaApi(501);
        startAndComplete(regularToken, 500);
        mockMvc.perform(post("/api/me/tickets/501/start").header(HttpHeaders.AUTHORIZATION, regularToken))
                .andExpect(status().isCreated());

        deactivate(500);
        deactivate(501);

        mockMvc.perform(get("/api/me/tickets?status=COMPLETED").header(HttpHeaders.AUTHORIZATION, regularToken))
                .andExpect(jsonPath("$[0].ticketId").value(500));
        mockMvc.perform(get("/api/profiles/adm-user"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stats.totalCompleted").value(1))
                .andExpect(jsonPath("$.history[0].ticketId").value(500));
        mockMvc.perform(post("/api/me/tickets/501/complete").header(HttpHeaders.AUTHORIZATION, regularToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"solutionUrl\":\"https://github.com/breno/solution\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
        mockMvc.perform(get("/api/profiles/adm-user")).andExpect(jsonPath("$.stats.totalCompleted").value(2));
        mockMvc.perform(post("/api/me/tickets/500/start").header(HttpHeaders.AUTHORIZATION,
                        "Bearer " + jwtService.generateAccessToken(other.getId(), other.getUsername())))
                .andExpect(status().isNotFound());
    }

    @Test
    void activate_shouldBringTheTicketBackAndBeIdempotent() throws Exception {
        createViaApi(500);
        deactivate(500);

        for (int i = 0; i < 2; i++) {
            mockMvc.perform(patch("/api/admin/tickets/500/active").header(HttpHeaders.AUTHORIZATION, maintainerToken)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"active\":true}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.active").value(true));
        }
        mockMvc.perform(get("/api/tickets/500")).andExpect(status().isOk());
        assertThat(ticketCount()).isEqualTo(1);
    }

    @Test
    void changeActive_shouldAnswer404ForAnUnknownIdAnd400ForABadBody() throws Exception {
        mockMvc.perform(patch("/api/admin/tickets/9999/active").header(HttpHeaders.AUTHORIZATION, maintainerToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":true}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TICKET_NOT_FOUND"));
        createViaApi(500);
        for (String payload : new String[]{"{}", "{\"active\":null}", "{\"active\":\"talvez\"}", "not json"}) {
            mockMvc.perform(patch("/api/admin/tickets/500/active").header(HttpHeaders.AUTHORIZATION, maintainerToken)
                            .contentType(MediaType.APPLICATION_JSON).content(payload))
                    .andExpect(status().isBadRequest());
        }
        assertThat(isActive(500)).isTrue();
    }

    private void startAndComplete(String token, long ticketId) throws Exception {
        mockMvc.perform(post("/api/me/tickets/" + ticketId + "/start").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/me/tickets/" + ticketId + "/complete").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"solutionUrl\":\"https://github.com/breno/solution\"}"))
                .andExpect(status().isOk());
    }

    private void createViaApi(long id) throws Exception {
        mockMvc.perform(post("/api/admin/tickets").header(HttpHeaders.AUTHORIZATION, maintainerToken)
                .contentType(MediaType.APPLICATION_JSON).content(body(id, "Chamado " + id))).andExpect(status().isCreated());
    }

    private void deactivate(long id) throws Exception {
        mockMvc.perform(patch("/api/admin/tickets/" + id + "/active").header(HttpHeaders.AUTHORIZATION, maintainerToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}")).andExpect(status().isOk());
    }

    private String tokenFromRealRefresh(User user) {
        try {
            String raw = refreshTokenService.issue(user).value();
            String json = mockMvc.perform(post("/api/auth/refresh").cookie(new Cookie("refresh_token", raw)))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            return "Bearer " + JsonPath.<String>read(json, "$.accessToken");
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private List<String> rolesOf(String bearer) {
        String payload = bearer.substring("Bearer ".length()).split("\\.")[1];
        String json = new String(java.util.Base64.getUrlDecoder().decode(payload));
        return JsonPath.read(json, "$.roles");
    }

    private String body(long id, String title) {
        return body(id, title, null);
    }

    private String body(long id, String title, String tagsInner) {
        String tags = tagsInner == null ? "" : ",\"tags\":[" + tagsInner + "]";
        return "{\"id\":" + id + ",\"title\":\"" + title + "\",\"shortDescription\":\"Descricao\",\"type\":\"BUG\","
                + "\"difficulty\":\"EASY\",\"templateRepositoryUrl\":\"" + TEMPLATE + "\"" + tags + "}";
    }

    private void insertTicket(long id, boolean active) {
        jdbc.update("""
                insert into ticket (id, title, short_description, type, difficulty, template_repository_url, active)
                values (?, 'T', 'd', 'BUG', 'EASY', ?, ?)
                """, id, TEMPLATE, active);
    }

    private int ticketCount() {
        return jdbc.queryForObject("select count(*) from ticket", Integer.class);
    }

    private boolean isActive(long id) {
        return jdbc.queryForObject("select active from ticket where id = ?", Boolean.class, id);
    }

    private List<Integer> runInParallel(int threads, Callable<Integer> action) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            CyclicBarrier start = new CyclicBarrier(threads);
            List<Future<Integer>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    start.await(10, TimeUnit.SECONDS);
                    return action.call();
                }));
            }
            List<Integer> results = new ArrayList<>();
            for (Future<Integer> future : futures) {
                results.add(future.get(30, TimeUnit.SECONDS));
            }
            return results;
        } finally {
            pool.shutdownNow();
        }
    }
}
