package io.github.obrenoxs.chamaodev.shared.config;

import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import io.github.obrenoxs.chamaodev.authentication.config.AppSecurityProperties;
import io.github.obrenoxs.chamaodev.authentication.service.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SecurityConfigIntegrationTest extends IntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private AppSecurityProperties properties;

    @Test
    void protectedRoute_shouldAnswer401JsonWithoutRedirectOrSession() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_TOKEN"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.path").value("/api/me"))
                .andExpect(header().doesNotExist(HttpHeaders.LOCATION))
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE))
                .andReturn();

        assertThat(result.getRequest().getSession(false)).isNull();
    }

    @Test
    void protectedRoute_shouldAnswerTokenExpiredForAnExpiredToken() throws Exception {
        String expired = tokenIssuedAt(Instant.now().minus(Duration.ofHours(1)));

        mockMvc.perform(get("/api/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + expired))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("TOKEN_EXPIRED"));
    }

    @Test
    void protectedRoute_shouldAnswerInvalidTokenForGarbage() throws Exception {
        mockMvc.perform(get("/api/me").header(HttpHeaders.AUTHORIZATION, "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
    }

    @Test
    void protectedRoute_shouldLetAValidTokenThrough() throws Exception {
        String valid = tokenIssuedAt(Instant.now());

        MvcResult result = mockMvc.perform(get("/api/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + valid))
                .andReturn();

        assertThat(result.getResponse().getStatus()).isNotIn(401, 403);
        assertThat(result.getRequest().getSession(false)).isNull();
    }

    @Test
    void adminRoutes_shouldRejectAnonymousAndNonMaintainers() throws Exception {
        mockMvc.perform(get("/api/admin/anything"))
                .andExpect(status().isUnauthorized());

        String valid = tokenIssuedAt(Instant.now());
        mockMvc.perform(get("/api/admin/anything").header(HttpHeaders.AUTHORIZATION, "Bearer " + valid))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void publicRoutes_shouldStayOpen() throws Exception {
        mockMvc.perform(get("/api/tickets?difficulty=EASY")).andExpect(status().isOk());
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void authEndpoints_shouldIgnoreAStaleAccessToken() throws Exception {
        String expired = tokenIssuedAt(Instant.now().minus(Duration.ofHours(1)));

        mockMvc.perform(post("/api/auth/logout").header(HttpHeaders.AUTHORIZATION, "Bearer " + expired))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/auth/refresh").header(HttpHeaders.AUTHORIZATION, "Bearer " + expired))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
    }

    @Test
    void login_shouldRedirectToGitHubAskingOnlyForReadUser() throws Exception {
        MvcResult result = mockMvc.perform(get("/oauth2/authorization/github"))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        String location = result.getResponse().getHeader(HttpHeaders.LOCATION);
        assertThat(location).startsWith("https://github.com/login/oauth/authorize")
                .contains("scope=read:user", "state=")
                .doesNotContain("client_secret");
    }

    @Test
    void login_shouldNotExposeASpringGeneratedLoginPage() throws Exception {
        mockMvc.perform(get("/login")).andExpect(status().isNotFound());
    }

    @Test
    void callbackWithoutAPriorLoginAttempt_shouldSendTheUserBackWithAGenericError() throws Exception {
        MvcResult result = mockMvc.perform(get("/login/oauth2/code/github?code=forged&state=forged"))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        assertThat(result.getResponse().getHeader(HttpHeaders.LOCATION))
                .isEqualTo("http://localhost:5173/auth/callback?error=login_failed");
        assertThat(result.getResponse().getHeader(HttpHeaders.SET_COOKIE)).isNull();
    }

    @Test
    void unknownRoutesOutsideTheApi_shouldNeverRedirectToALoginScreen() throws Exception {
        mockMvc.perform(get("/anything")).andExpect(status().isNotFound());
    }

    private String tokenIssuedAt(Instant instant) {
        return new JwtService(properties, Clock.fixed(instant, ZoneOffset.UTC)).generateAccessToken(42L, "breno");
    }
}
