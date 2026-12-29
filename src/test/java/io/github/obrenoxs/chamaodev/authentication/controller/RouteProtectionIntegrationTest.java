package io.github.obrenoxs.chamaodev.authentication.controller;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import io.github.obrenoxs.chamaodev.authentication.config.AppSecurityProperties;
import io.github.obrenoxs.chamaodev.authentication.service.JwtService;
import io.github.obrenoxs.chamaodev.authentication.service.RefreshTokenService;
import io.github.obrenoxs.chamaodev.authentication.service.RefreshTokenService.IssuedToken;
import io.github.obrenoxs.chamaodev.user.entity.User;
import io.github.obrenoxs.chamaodev.user.service.UserService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RouteProtectionIntegrationTest extends IntegrationTestBase {

    private static final long GITHUB_ID = 9_300_001L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private AppSecurityProperties properties;

    @Autowired
    private RefreshTokenService refreshTokenService;

    @Autowired
    private UserService userService;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from app_user where github_id = ?", GITHUB_ID);
    }

    @Test
    void validToken_shouldOpenAProtectedRoute() throws Exception {
        User user = createUser();

        me(jwtService.generateAccessToken(user.getId(), user.getUsername()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("breno-rotas"));
    }

    @Test
    void missingOrWrongSchemeToken_shouldBeRejected() throws Exception {
        mockMvc.perform(get("/api/me")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
        mockMvc.perform(get("/api/me").header(HttpHeaders.AUTHORIZATION, "Basic YTpi"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/me").header(HttpHeaders.AUTHORIZATION, "Bearer "))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void expiredToken_shouldBeRejectedAsExpired() throws Exception {
        User user = createUser();
        String expired = tokenFor(properties, user, Instant.now().minus(Duration.ofHours(1)));

        me(expired).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("TOKEN_EXPIRED"));
    }

    @Test
    void tamperedPayload_shouldBeRejected() throws Exception {
        User user = createUser();
        String[] parts = jwtService.generateAccessToken(user.getId(), user.getUsername()).split("\\.");
        String forgedPayload = base64Url("{\"sub\":\"1\",\"username\":\"admin\",\"iss\":\"chama-o-dev\","
                + "\"iat\":" + Instant.now().getEpochSecond() + ",\"exp\":" + Instant.now().plusSeconds(600).getEpochSecond() + "}");

        me(parts[0] + "." + forgedPayload + "." + parts[2])
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
    }

    @Test
    void tamperedSignature_shouldBeRejected() throws Exception {
        User user = createUser();
        String token = jwtService.generateAccessToken(user.getId(), user.getUsername());
        int signatureStart = token.lastIndexOf('.') + 1;
        char first = token.charAt(signatureStart);
        String tampered = token.substring(0, signatureStart) + (first == 'A' ? 'B' : 'A') + token.substring(signatureStart + 1);

        me(tampered).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
    }

    @Test
    void tokenFromAnotherIssuer_shouldBeRejected() throws Exception {
        User user = createUser();
        AppSecurityProperties evilIssuer = new AppSecurityProperties("evil-issuer", properties.jwtSecret(),
                properties.accessTokenTtl(), properties.refreshTokenTtl(), false);

        me(tokenFor(evilIssuer, user, Instant.now())).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
    }

    @Test
    void tokenSignedWithAnotherKey_shouldBeRejected() throws Exception {
        User user = createUser();
        String otherSecret = Base64.getEncoder().encodeToString("another-key-another-key-another-key!!".getBytes(StandardCharsets.UTF_8));
        AppSecurityProperties otherKey = new AppSecurityProperties(properties.issuer(), otherSecret,
                properties.accessTokenTtl(), properties.refreshTokenTtl(), false);

        me(tokenFor(otherKey, user, Instant.now())).andExpect(status().isUnauthorized());
    }

    @Test
    void algNoneToken_shouldBeRejected() throws Exception {
        long now = Instant.now().getEpochSecond();
        String unsigned = base64Url("{\"alg\":\"none\",\"typ\":\"JWT\"}") + "."
                + base64Url("{\"sub\":\"1\",\"username\":\"admin\",\"iss\":\"chama-o-dev\",\"iat\":" + now
                + ",\"exp\":" + (now + 600) + "}") + ".";

        me(unsigned).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
    }

    @Test
    void validSignatureButNonNumericSubject_shouldBeRejected() throws Exception {
        SecretKeySpec key = new SecretKeySpec(properties.jwtSecretBytes(), "HmacSHA256");
        NimbusJwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(properties.issuer()).subject("not-a-number")
                .claim("username", "x").issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(600)).build();
        String token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();

        me(token).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
    }

    @Test
    void publicRoutes_shouldWorkWithoutToken() throws Exception {
        mockMvc.perform(get("/api/tickets?difficulty=EASY")).andExpect(status().isOk());
        int profileStatus = mockMvc.perform(get("/api/profiles/someone")).andReturn().getResponse().getStatus();
        assertThat(profileStatus).isNotIn(401, 403);
    }

    @Test
    void refreshAndLogout_shouldHandleRequestsWithoutCookie() throws Exception {
        mockMvc.perform(post("/api/auth/refresh"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
        mockMvc.perform(post("/api/auth/logout")).andExpect(status().isNoContent());
    }

    @Test
    void refreshEndpoints_shouldOnlyBePublicForPost() throws Exception {
        mockMvc.perform(get("/api/auth/refresh")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/auth/logout")).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshCycle_shouldRotateDetectReuseAndRevokeEverything() throws Exception {
        User user = createUser();
        String first = refreshTokenService.issue(user).value();

        var firstRefresh = refresh(first).andExpect(status().isOk()).andExpect(jsonPath("$.expiresIn").value(900)).andReturn();
        String second = cookieValue(firstRefresh.getResponse().getHeader(HttpHeaders.SET_COOKIE));
        assertThat(second).isNotEqualTo(first);

        String accessToken = jsonField(firstRefresh.getResponse().getContentAsString(), "accessToken");
        me(accessToken).andExpect(status().isOk());

        refresh(first).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
        refresh(second).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));

        assertThat(activeTokens(user)).isZero();
    }

    @Test
    void logout_shouldRevokeTheTokenAndBeIdempotent() throws Exception {
        User user = createUser();
        IssuedToken issued = refreshTokenService.issue(user);

        logout(issued.value()).andExpect(status().isNoContent());
        logout(issued.value()).andExpect(status().isNoContent());

        assertThat(activeTokens(user)).isZero();
        refresh(issued.value()).andExpect(status().isUnauthorized());
    }

    private ResultActions me(String token) throws Exception {
        return mockMvc.perform(get("/api/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }

    private ResultActions refresh(String refreshToken) throws Exception {
        return mockMvc.perform(post("/api/auth/refresh").cookie(new Cookie("refresh_token", refreshToken)));
    }

    private ResultActions logout(String refreshToken) throws Exception {
        return mockMvc.perform(post("/api/auth/logout").cookie(new Cookie("refresh_token", refreshToken)));
    }

    private User createUser() {
        return userService.upsert(GITHUB_ID, "breno-rotas", "Breno", null);
    }

    private int activeTokens(User user) {
        Integer count = jdbc.queryForObject(
                "select count(*) from refresh_token where user_id = ? and revoked_at is null", Integer.class, user.getId());
        return count == null ? 0 : count;
    }

    private static String tokenFor(AppSecurityProperties props, User user, Instant issuedAt) {
        return new JwtService(props, Clock.fixed(issuedAt, ZoneOffset.UTC)).generateAccessToken(user.getId(), user.getUsername());
    }

    private static String cookieValue(String setCookie) {
        return setCookie.substring("refresh_token=".length(), setCookie.indexOf(';'));
    }

    private static String jsonField(String json, String field) {
        String marker = "\"" + field + "\":\"";
        int start = json.indexOf(marker) + marker.length();
        return json.substring(start, json.indexOf('"', start));
    }

    private static String base64Url(String text) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }
}
