package io.github.obrenoxs.chamaodev.user.controller;

import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import io.github.obrenoxs.chamaodev.authentication.service.JwtService;
import io.github.obrenoxs.chamaodev.user.entity.User;
import io.github.obrenoxs.chamaodev.user.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UserControllerIntegrationTest extends IntegrationTestBase {

    private static final long GITHUB_ID_A = 9_200_001L;
    private static final long GITHUB_ID_B = 9_200_002L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserService userService;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from app_user where github_id in (?, ?)", GITHUB_ID_A, GITHUB_ID_B);
    }

    @Test
    void me_shouldReturnTheLoggedUser() throws Exception {
        User user = userService.upsert(GITHUB_ID_A, "breno", "Breno", "https://avatar/1");

        mockMvc.perform(get("/api/me").header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.githubId").value(GITHUB_ID_A))
                .andExpect(jsonPath("$.username").value("breno"))
                .andExpect(jsonPath("$.name").value("Breno"))
                .andExpect(jsonPath("$.avatarUrl").value("https://avatar/1"))
                .andExpect(jsonPath("$.id").doesNotExist());
    }

    @Test
    void me_shouldIgnoreAnyUserIdSentByTheClient() throws Exception {
        User me = userService.upsert(GITHUB_ID_A, "breno", "Breno", null);
        User other = userService.upsert(GITHUB_ID_B, "outra-pessoa", "Outra", null);

        mockMvc.perform(get("/api/me?id=" + other.getId() + "&userId=" + other.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("breno"));
    }

    @Test
    void me_shouldAnswer404WhenTheAccountOfAValidTokenWasDeleted() throws Exception {
        User user = userService.upsert(GITHUB_ID_A, "breno", "Breno", null);
        String token = bearer(user);
        jdbc.update("delete from app_user where id = ?", user.getId());

        mockMvc.perform(get("/api/me").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    @Test
    void me_shouldRequireAToken() throws Exception {
        mockMvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
    }

    @Test
    void me_shouldNotAcceptOtherMethods() throws Exception {
        User user = userService.upsert(GITHUB_ID_A, "breno", "Breno", null);

        mockMvc.perform(post("/api/me").header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isMethodNotAllowed());
    }

    private String bearer(User user) {
        return "Bearer " + jwtService.generateAccessToken(user.getId(), user.getUsername());
    }
}
