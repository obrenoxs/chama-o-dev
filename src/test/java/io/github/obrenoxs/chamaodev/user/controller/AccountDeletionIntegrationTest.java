package io.github.obrenoxs.chamaodev.user.controller;

import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import io.github.obrenoxs.chamaodev.authentication.service.JwtService;
import io.github.obrenoxs.chamaodev.authentication.service.RefreshTokenService;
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
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AccountDeletionIntegrationTest extends IntegrationTestBase {

    private static final long GITHUB_ID_A = 9_850_001L;
    private static final long GITHUB_ID_B = 9_850_002L;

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

    private User userA;
    private User userB;
    private String tokenA;
    private String tokenB;
    private String refreshA;
    private String refreshB;

    @BeforeEach
    void seed() {
        cleanUp();
        userA = userService.upsert(GITHUB_ID_A, "Conta-Ana", "Ana", null);
        userB = userService.upsert(GITHUB_ID_B, "conta-bia", "Bia", null);
        tokenA = "Bearer " + jwtService.generateAccessToken(userA.getId(), userA.getUsername());
        tokenB = "Bearer " + jwtService.generateAccessToken(userB.getId(), userB.getUsername());
        refreshA = refreshTokenService.issue(userA).value();
        refreshB = refreshTokenService.issue(userB).value();

        insertTicket(1);
        insertTicket(2);
        insertTicket(3);
        jdbc.update("insert into user_ticket (user_id, ticket_id, status, started_at) values (?, 1, 'IN_PROGRESS', now())", userA.getId());
        insertCompleted(userA.getId(), 2);
        insertCompleted(userB.getId(), 2);
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from user_ticket");
        jdbc.update("delete from ticket_tag");
        jdbc.update("delete from ticket");
        jdbc.update("delete from app_user where github_id in (?, ?)", GITHUB_ID_A, GITHUB_ID_B);
    }

    @Test
    void delete_shouldRemoveTheUserAndCascadeProgressAndSessionsLeavingOthersAndTheCatalogIntact() throws Exception {
        assertThat(count("user_ticket", userA.getId())).isEqualTo(2);
        assertThat(count("refresh_token", userA.getId())).isEqualTo(1);

        mockMvc.perform(delete("/api/me").header(HttpHeaders.AUTHORIZATION, tokenA)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"confirmUsername\":\"conta-ana\"}"))
                .andExpect(status().isNoContent());

        assertThat(jdbc.queryForObject("select count(*) from app_user where id = ?", Integer.class, userA.getId())).isZero();
        assertThat(count("user_ticket", userA.getId())).isZero();
        assertThat(count("refresh_token", userA.getId())).isZero();
        assertThat(count("user_ticket", userB.getId())).isEqualTo(1);
        assertThat(count("refresh_token", userB.getId())).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from app_user where id = ?", Integer.class, userB.getId())).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from ticket", Integer.class)).isEqualTo(3);
    }

    @Test
    void delete_shouldAnswer422AndDeleteNothingWhenTheConfirmationIsWrong() throws Exception {
        mockMvc.perform(delete("/api/me").header(HttpHeaders.AUTHORIZATION, tokenA)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"confirmUsername\":\"outra-pessoa\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("ACCOUNT_DELETION_NOT_CONFIRMED"));

        assertThat(jdbc.queryForObject("select count(*) from app_user where id = ?", Integer.class, userA.getId())).isEqualTo(1);
        assertThat(count("user_ticket", userA.getId())).isEqualTo(2);
        assertThat(count("refresh_token", userA.getId())).isEqualTo(1);
    }

    @Test
    void delete_shouldNotAcceptTheUsernameOfAnotherAccount() throws Exception {
        mockMvc.perform(delete("/api/me").header(HttpHeaders.AUTHORIZATION, tokenA)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"confirmUsername\":\"conta-bia\"}"))
                .andExpect(status().isUnprocessableEntity());

        assertThat(jdbc.queryForObject("select count(*) from app_user where id in (?, ?)", Integer.class,
                userA.getId(), userB.getId())).isEqualTo(2);
    }

    @Test
    void delete_shouldAnswer400WhenTheBodyIsMissingBlankOrMalformed() throws Exception {
        mockMvc.perform(delete("/api/me").header(HttpHeaders.AUTHORIZATION, tokenA))
                .andExpect(status().isBadRequest());
        for (String body : new String[]{"{}", "{\"confirmUsername\":\"  \"}", "not json"}) {
            mockMvc.perform(delete("/api/me").header(HttpHeaders.AUTHORIZATION, tokenA)
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        assertThat(jdbc.queryForObject("select count(*) from app_user where id = ?", Integer.class, userA.getId())).isEqualTo(1);
    }

    @Test
    void delete_shouldAnswer401WithoutToken() throws Exception {
        mockMvc.perform(delete("/api/me").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"confirmUsername\":\"conta-ana\"}"))
                .andExpect(status().isUnauthorized());
        assertThat(jdbc.queryForObject("select count(*) from app_user where id = ?", Integer.class, userA.getId())).isEqualTo(1);
    }

    @Test
    void afterDeletion_thePublicProfileDisappearsAndTheOldTokenHasNoEffect() throws Exception {
        mockMvc.perform(get("/api/profiles/conta-ana")).andExpect(status().isOk());
        deleteAccountA();

        mockMvc.perform(get("/api/profiles/conta-ana"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        mockMvc.perform(get("/api/me").header(HttpHeaders.AUTHORIZATION, tokenA))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        mockMvc.perform(post("/api/me/tickets/3/start").header(HttpHeaders.AUTHORIZATION, tokenA))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
        assertThat(jdbc.queryForObject("select count(*) from user_ticket where ticket_id = 3", Integer.class)).isZero();
        mockMvc.perform(delete("/api/me").header(HttpHeaders.AUTHORIZATION, tokenA)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"confirmUsername\":\"conta-ana\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void afterDeletion_theRefreshTokenStopsWorkingAndLogoutStillSucceeds() throws Exception {
        deleteAccountA();

        mockMvc.perform(post("/api/auth/refresh").cookie(new Cookie("refresh_token", refreshA)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
        mockMvc.perform(post("/api/auth/logout").cookie(new Cookie("refresh_token", refreshA)))
                .andExpect(status().isNoContent());
    }

    @Test
    void afterDeletion_theOtherUserKeepsWorkingNormally() throws Exception {
        deleteAccountA();

        mockMvc.perform(get("/api/me").header(HttpHeaders.AUTHORIZATION, tokenB)).andExpect(status().isOk());
        mockMvc.perform(get("/api/profiles/conta-bia")).andExpect(status().isOk())
                .andExpect(jsonPath("$.stats.totalCompleted").value(1));
        mockMvc.perform(post("/api/auth/refresh").cookie(new Cookie("refresh_token", refreshB)))
                .andExpect(status().isOk());
    }

    private void deleteAccountA() throws Exception {
        mockMvc.perform(delete("/api/me").header(HttpHeaders.AUTHORIZATION, tokenA)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"confirmUsername\":\"CONTA-ANA\"}"))
                .andExpect(status().isNoContent());
    }

    private int count(String table, long userId) {
        return jdbc.queryForObject("select count(*) from " + table + " where user_id = ?", Integer.class, userId);
    }

    private void insertTicket(long id) {
        jdbc.update("""
                insert into ticket (id, title, short_description, type, difficulty, template_repository_url)
                values (?, ?, 'desc', 'BUG', 'EASY', 'https://github.com/example/template')
                """, id, "Ticket " + id);
    }

    private void insertCompleted(long userId, long ticketId) {
        jdbc.update("""
                insert into user_ticket (user_id, ticket_id, status, started_at, completed_at, solution_url, ci_status, ci_checked_at)
                values (?, ?, 'COMPLETED', now() - interval '1 hour', now(), 'https://github.com/a/b', 'PASSING', now())
                """, userId, ticketId);
    }
}
