package io.github.obrenoxs.chamaodev.shared.config;

import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import io.github.obrenoxs.chamaodev.LogCapture;
import io.github.obrenoxs.chamaodev.authentication.service.JwtService;
import io.github.obrenoxs.chamaodev.authentication.service.RefreshTokenService;
import io.github.obrenoxs.chamaodev.user.entity.User;
import io.github.obrenoxs.chamaodev.user.service.UserService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(SafeLoggingIntegrationTest.BoomController.class)
class SafeLoggingIntegrationTest extends IntegrationTestBase {

    private static final long GITHUB_ID = 9_870_001L;
    private static final String FAKE_AUTHORIZATION = "FAKE-AUTH-HEADER-VALUE-123";
    private static final String FAKE_COOKIE = "FAKE-COOKIE-VALUE-456";
    private static final String FAKE_CLIENT_SECRET = "FAKE-CLIENT-SECRET-789";
    private static final String FAKE_BODY_SECRET = "FAKE-BODY-PASSWORD-321";
    private static final String FAKE_QUERY_TOKEN = "FAKE-QUERY-TOKEN-654";

    @RestController
    static class BoomController {
        @PostMapping("/api/me/test-boom")
        void boom(@RequestBody String body) {
            throw new IllegalStateException("simulated failure");
        }
    }

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserService userService;
    @Autowired
    private RefreshTokenService refreshTokenService;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private JdbcTemplate jdbc;

    private User user;

    @BeforeEach
    void seed() {
        cleanUp();
        user = userService.upsert(GITHUB_ID, "log-user", "Log User", null);
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from app_user where github_id = ?", GITHUB_ID);
    }

    private static void assertNoneOf(String logs, String... forbidden) {
        for (String value : forbidden) {
            assertThat(logs).as("log must not contain " + value).doesNotContain(value);
        }
    }

    private static String sha256(String value) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void refreshTokenReuse_shouldLogTheEventWithoutAnyTokenValue() throws Exception {
        String original = refreshTokenService.issue(user).value();
        try (LogCapture logs = LogCapture.start()) {
            MockHttpServletResponse first = mockMvc.perform(post("/api/auth/refresh")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + FAKE_AUTHORIZATION)
                            .cookie(new Cookie("refresh_token", original)))
                    .andExpect(status().isOk()).andReturn().getResponse();
            String rotated = first.getCookie("refresh_token").getValue();
            String accessToken = first.getContentAsString();

            mockMvc.perform(post("/api/auth/refresh")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + FAKE_AUTHORIZATION)
                            .cookie(new Cookie("refresh_token", original)))
                    .andExpect(status().isUnauthorized());

            String text = logs.text();
            assertThat(text).contains("Refresh token reuse detected for user " + user.getId());
            assertNoneOf(text, original, rotated, sha256(original), sha256(rotated), FAKE_AUTHORIZATION, "Bearer ",
                    "refresh_token=");
            assertThat(accessToken).isNotBlank();
            assertNoneOf(text, accessToken.replaceAll(".*\"accessToken\":\"([^\"]+)\".*", "$1"));
        }
    }

    @Test
    void loginFailure_shouldLogOnlyTheExceptionTypeEvenWithSecretsInTheRequest() throws Exception {
        try (LogCapture logs = LogCapture.start()) {
            mockMvc.perform(get("/login/oauth2/code/github")
                            .param("code", "FAKE-OAUTH-CODE-987")
                            .param("state", "FAKE-STATE-VALUE")
                            .param("client_secret", FAKE_CLIENT_SECRET)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + FAKE_AUTHORIZATION)
                            .cookie(new Cookie("JSESSIONID", FAKE_COOKIE)))
                    .andExpect(status().is3xxRedirection());

            String text = logs.text();
            assertThat(text).contains("GitHub login failed: ");
            assertNoneOf(text, FAKE_CLIENT_SECRET, FAKE_AUTHORIZATION, FAKE_COOKIE, "FAKE-OAUTH-CODE-987",
                    "FAKE-STATE-VALUE");
        }
    }

    @Test
    void unexpectedError_shouldLogThePathButNeverHeadersCookiesBodyOrQuery() throws Exception {
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getUsername());
        try (LogCapture logs = LogCapture.start()) {
            mockMvc.perform(post("/api/me/test-boom?token=" + FAKE_QUERY_TOKEN)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                            .cookie(new Cookie("refresh_token", FAKE_COOKIE))
                            .contentType(MediaType.TEXT_PLAIN)
                            .content("password=" + FAKE_BODY_SECRET))
                    .andExpect(status().isInternalServerError());

            String text = logs.text();
            assertThat(text).contains("Unexpected error on /api/me/test-boom");
            assertNoneOf(text, accessToken, FAKE_COOKIE, FAKE_BODY_SECRET, FAKE_QUERY_TOKEN, "Bearer ");
        }
    }
}
