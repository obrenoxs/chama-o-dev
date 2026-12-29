package io.github.obrenoxs.chamaodev.profile.controller;

import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import io.github.obrenoxs.chamaodev.user.entity.User;
import io.github.obrenoxs.chamaodev.user.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProfileIntegrationTest extends IntegrationTestBase {

    private static final long GITHUB_ID_A = 9_840_001L;
    private static final long GITHUB_ID_B = 9_840_002L;
    private static final long GITHUB_ID_NEWBIE = 9_840_003L;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserService userService;
    @Autowired
    private JdbcTemplate jdbc;

    private long userA;
    private long userB;

    @BeforeEach
    void seed() {
        cleanUp();
        userA = upsert(GITHUB_ID_A, "Perfil-Ana", "Ana");
        userB = upsert(GITHUB_ID_B, "perfil-bia", "Bia");
        upsert(GITHUB_ID_NEWBIE, "perfil-novato", "Novato");

        jdbc.update("insert into tag (name) values ('jpa'), ('sql'), ('rest')");
        insertTicket(1, "EASY", "BUG", true);
        insertTicket(2, "EASY", "FEATURE", true);
        insertTicket(3, "HARD", "BUG", false);
        insertTicket(4, "MEDIUM", "FEATURE", true);
        tag(1, "jpa");
        tag(1, "sql");
        tag(2, "jpa");
        tag(3, "rest");
        tag(4, "sql");

        insertCompleted(userA, 1, "2026-01-01T10:00:00Z", "2026-01-02T10:00:00Z");
        insertCompleted(userA, 2, "2026-01-03T10:00:00Z", "2026-01-03T10:30:00Z");
        insertCompleted(userA, 3, "2026-01-05T10:00:00Z", "2026-01-05T12:00:00Z");
        jdbc.update("insert into user_ticket (user_id, ticket_id, status, started_at) values (?, 4, 'IN_PROGRESS', now())", userA);
        insertCompleted(userB, 4, "2026-02-01T10:00:00Z", "2026-02-01T11:00:00Z");
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from user_ticket");
        jdbc.update("delete from ticket_tag");
        jdbc.update("delete from ticket");
        jdbc.update("delete from tag");
        jdbc.update("delete from app_user where github_id in (?, ?, ?)", GITHUB_ID_A, GITHUB_ID_B, GITHUB_ID_NEWBIE);
    }

    @Test
    void profile_shouldBePublicAndShowStatsAndHistoryNewestFirstWithDuration() throws Exception {
        mockMvc.perform(get("/api/profiles/perfil-ana"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("Perfil-Ana"))
                .andExpect(jsonPath("$.name").value("Ana"))
                .andExpect(jsonPath("$.stats.totalCompleted").value(3))
                .andExpect(jsonPath("$.stats.byDifficulty.EASY").value(2))
                .andExpect(jsonPath("$.stats.byDifficulty.MEDIUM").value(0))
                .andExpect(jsonPath("$.stats.byDifficulty.HARD").value(1))
                .andExpect(jsonPath("$.stats.byType.BUG").value(2))
                .andExpect(jsonPath("$.stats.byType.FEATURE").value(1))
                .andExpect(jsonPath("$.stats.tags[0]").value("jpa"))
                .andExpect(jsonPath("$.stats.tags[1]").value("rest"))
                .andExpect(jsonPath("$.stats.tags[2]").value("sql"))
                .andExpect(jsonPath("$.stats.tags.length()").value(3))
                .andExpect(jsonPath("$.history.length()").value(3))
                .andExpect(jsonPath("$.history[0].ticketId").value(3))
                .andExpect(jsonPath("$.history[1].ticketId").value(2))
                .andExpect(jsonPath("$.history[2].ticketId").value(1))
                .andExpect(jsonPath("$.history[0].durationSeconds").value(7200))
                .andExpect(jsonPath("$.history[1].durationSeconds").value(1800))
                .andExpect(jsonPath("$.history[2].durationSeconds").value(86400))
                .andExpect(jsonPath("$.history[2].solutionUrl").value("https://github.com/a/b"))
                .andExpect(jsonPath("$.history[2].ciStatus").value("PASSING"))
                .andExpect(jsonPath("$.history[2].tags[0]").value("jpa"));
    }

    @Test
    void profile_shouldKeepDeactivatedTicketsInTheHistory() throws Exception {
        mockMvc.perform(get("/api/profiles/perfil-ana"))
                .andExpect(jsonPath("$.history[?(@.ticketId == 3)]").isNotEmpty());
    }

    @Test
    void profile_shouldNeverShowTicketsStillInProgress() throws Exception {
        mockMvc.perform(get("/api/profiles/perfil-ana"))
                .andExpect(jsonPath("$.history[?(@.ticketId == 4)]").isEmpty())
                .andExpect(jsonPath("$.stats.byDifficulty.MEDIUM").value(0));
    }

    @Test
    void profile_shouldReturnZerosAndEmptyListsForAUserWithoutCompletions() throws Exception {
        mockMvc.perform(get("/api/profiles/perfil-novato"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stats.totalCompleted").value(0))
                .andExpect(jsonPath("$.stats.byDifficulty.EASY").value(0))
                .andExpect(jsonPath("$.stats.byDifficulty.MEDIUM").value(0))
                .andExpect(jsonPath("$.stats.byDifficulty.HARD").value(0))
                .andExpect(jsonPath("$.stats.byType.BUG").value(0))
                .andExpect(jsonPath("$.stats.byType.FEATURE").value(0))
                .andExpect(jsonPath("$.stats.tags").isEmpty())
                .andExpect(jsonPath("$.history").isEmpty());
    }

    @Test
    void profile_shouldFindTheUsernameIgnoringCase() throws Exception {
        mockMvc.perform(get("/api/profiles/PERFIL-ANA")).andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("Perfil-Ana"));
        mockMvc.perform(get("/api/profiles/perfil-ANA")).andExpect(status().isOk());
    }

    @Test
    void profile_shouldAnswer404ForUnknownOrInvalidUsernames() throws Exception {
        mockMvc.perform(get("/api/profiles/ninguem-assim-9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        mockMvc.perform(get("/api/profiles/a_b")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/profiles/" + "a".repeat(40))).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/profiles/{username}", "ana' or 1=1")).andExpect(status().isNotFound());
    }

    @Test
    void profile_shouldRejectAnEncodedSemicolonBeforeReachingTheController() throws Exception {
        mockMvc.perform(get("/api/profiles/{username}", "ana'; drop table app_user;--"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void profile_shouldNeverExposeInternalIdsOrTheGithubId() throws Exception {
        String body = mockMvc.perform(get("/api/profiles/perfil-ana"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").doesNotExist())
                .andExpect(jsonPath("$.githubId").doesNotExist())
                .andExpect(jsonPath("$.history[0].id").doesNotExist())
                .andExpect(jsonPath("$.history[0].userId").doesNotExist())
                .andReturn().getResponse().getContentAsString();

        assertThat(body).doesNotContain("githubId").doesNotContain(String.valueOf(GITHUB_ID_A))
                .doesNotContain("\"id\"").doesNotContain("userId");
    }

    @Test
    void profile_shouldNotLeakDataFromAnotherUser() throws Exception {
        mockMvc.perform(get("/api/profiles/perfil-bia"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stats.totalCompleted").value(1))
                .andExpect(jsonPath("$.history.length()").value(1))
                .andExpect(jsonPath("$.history[0].ticketId").value(4))
                .andExpect(jsonPath("$.stats.byDifficulty.EASY").value(0))
                .andExpect(jsonPath("$.stats.tags[0]").value("sql"))
                .andExpect(jsonPath("$.stats.tags.length()").value(1));
    }

    @Test
    void profile_shouldShowTheUserWhoLoggedInMostRecentlyWhenTwoShareTheName() throws Exception {
        long old = upsert(9_840_010L, "nome-trocado", "Dono antigo");
        long current = upsert(9_840_011L, "nome-trocado", "Dono novo");
        try {
            setLastLogin(old, "2026-01-01T10:00:00Z");
            setLastLogin(current, "2026-02-01T10:00:00Z");

            mockMvc.perform(get("/api/profiles/nome-trocado"))
                    .andExpect(jsonPath("$.name").value("Dono novo"));

            userService.upsert(9_840_010L, "nome-trocado", "Dono antigo", null);
            mockMvc.perform(get("/api/profiles/nome-trocado"))
                    .andExpect(jsonPath("$.name").value("Dono antigo"));
        } finally {
            jdbc.update("delete from app_user where github_id in (9840010, 9840011)");
        }
    }

    private long upsert(long githubId, String username, String name) {
        User user = userService.upsert(githubId, username, name, null);
        return user.getId();
    }

    private void setLastLogin(long userId, String instant) {
        jdbc.update("update app_user set last_login_at = ?::timestamptz where id = ?", instant, userId);
    }

    private void insertTicket(long id, String difficulty, String type, boolean active) {
        jdbc.update("""
                insert into ticket (id, title, short_description, type, difficulty, template_repository_url, active)
                values (?, ?, 'desc', ?, ?, 'https://github.com/example/template', ?)
                """, id, "Ticket " + id, type, difficulty, active);
    }

    private void tag(long ticketId, String tagName) {
        jdbc.update("insert into ticket_tag (ticket_id, tag_id) select ?, id from tag where name = ?", ticketId, tagName);
    }

    private void insertCompleted(long userId, long ticketId, String startedAt, String completedAt) {
        jdbc.update("""
                insert into user_ticket (user_id, ticket_id, status, started_at, completed_at, solution_url, ci_status, ci_checked_at)
                values (?, ?, 'COMPLETED', ?::timestamptz, ?::timestamptz, 'https://github.com/a/b', 'PASSING', ?::timestamptz)
                """, userId, ticketId, startedAt, completedAt, completedAt);
    }
}
