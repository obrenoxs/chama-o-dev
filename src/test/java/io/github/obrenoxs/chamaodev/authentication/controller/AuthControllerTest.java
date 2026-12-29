package io.github.obrenoxs.chamaodev.authentication.controller;

import io.github.obrenoxs.chamaodev.authentication.config.AppSecurityProperties;
import io.github.obrenoxs.chamaodev.authentication.dto.RefreshResponse;
import io.github.obrenoxs.chamaodev.authentication.service.JwtService;
import io.github.obrenoxs.chamaodev.authentication.service.RefreshTokenCookies;
import io.github.obrenoxs.chamaodev.authentication.service.RoleResolver;
import io.github.obrenoxs.chamaodev.authentication.service.RefreshTokenService;
import io.github.obrenoxs.chamaodev.authentication.service.RefreshTokenService.IssuedToken;
import io.github.obrenoxs.chamaodev.authentication.service.RefreshTokenService.Rotation;
import io.github.obrenoxs.chamaodev.shared.exception.GlobalExceptionHandler;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthControllerTest {

    private static final Instant NOW = Instant.parse("2026-01-01T12:00:00Z");

    private final RefreshTokenService refreshTokenService = mock(RefreshTokenService.class);
    private final JwtService jwtService = mock(JwtService.class);
    private final RoleResolver roleResolver = mock(RoleResolver.class);
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        AppSecurityProperties properties = new AppSecurityProperties(
                "chama-o-dev", "unused", Duration.ofMinutes(15), Duration.ofDays(14), true);
        RefreshTokenCookies cookies = new RefreshTokenCookies(properties, Clock.fixed(NOW, ZoneOffset.UTC));
        AuthController controller = new AuthController(refreshTokenService, cookies, jwtService, properties, roleResolver);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void refresh_shouldReturnAccessTokenAndRotateTheCookie() throws Exception {
        IssuedToken newToken = new IssuedToken("new-refresh", NOW.plus(Duration.ofDays(14)));
        when(refreshTokenService.rotate("old-refresh")).thenReturn(Optional.of(new Rotation(newToken, 42L, "breno")));
        when(roleResolver.rolesOf(42L)).thenReturn(List.of());
        when(jwtService.generateAccessToken(42L, "breno", List.of())).thenReturn("access-jwt");

        String setCookie = mockMvc.perform(post("/api/auth/refresh").cookie(new Cookie("refresh_token", "old-refresh")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access-jwt"))
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andReturn().getResponse().getHeader(HttpHeaders.SET_COOKIE);

        assertThat(setCookie).startsWith("refresh_token=new-refresh")
                .contains("HttpOnly", "Secure", "SameSite=Lax", "Path=/api/auth", "Max-Age=1209600");
    }

    @Test
    void refresh_shouldReturn401AndClearTheCookieWhenTheTokenIsRejected() throws Exception {
        when(refreshTokenService.rotate("stolen")).thenReturn(Optional.empty());

        String setCookie = mockMvc.perform(post("/api/auth/refresh").cookie(new Cookie("refresh_token", "stolen")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"))
                .andExpect(jsonPath("$.path").value("/api/auth/refresh"))
                .andExpect(jsonPath("$.accessToken").doesNotExist())
                .andReturn().getResponse().getHeader(HttpHeaders.SET_COOKIE);

        assertThat(setCookie).startsWith("refresh_token=;").contains("Max-Age=0", "Path=/api/auth");
    }

    @Test
    void refresh_shouldReturn401WhenThereIsNoCookie() throws Exception {
        when(refreshTokenService.rotate(null)).thenReturn(Optional.empty());

        mockMvc.perform(post("/api/auth/refresh"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
    }

    @Test
    void refresh_shouldOnlyAcceptPost() throws Exception {
        mockMvc.perform(get("/api/auth/refresh")).andExpect(status().isMethodNotAllowed());
    }

    @Test
    void logout_shouldRevokeTheTokenAndClearTheCookie() throws Exception {
        String setCookie = mockMvc.perform(post("/api/auth/logout").cookie(new Cookie("refresh_token", "my-token")))
                .andExpect(status().isNoContent())
                .andReturn().getResponse().getHeader(HttpHeaders.SET_COOKIE);

        verify(refreshTokenService).revoke("my-token");
        assertThat(setCookie).startsWith("refresh_token=;").contains("Max-Age=0");
    }

    @Test
    void logout_shouldBeIdempotentWithoutCookie() throws Exception {
        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isNoContent())
                .andExpect(header().exists(HttpHeaders.SET_COOKIE));

        verify(refreshTokenService).revoke(null);
    }

    @Test
    void refreshResponse_shouldNotExposeTheAccessTokenInToString() {
        assertThat(new RefreshResponse("secret-jwt", 900).toString()).doesNotContain("secret-jwt");
    }
}
