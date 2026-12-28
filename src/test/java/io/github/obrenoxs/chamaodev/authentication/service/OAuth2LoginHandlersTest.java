package io.github.obrenoxs.chamaodev.authentication.service;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.github.obrenoxs.chamaodev.authentication.config.AppFrontendProperties;
import io.github.obrenoxs.chamaodev.authentication.config.AppSecurityProperties;
import io.github.obrenoxs.chamaodev.authentication.service.RefreshTokenService.IssuedToken;
import io.github.obrenoxs.chamaodev.user.entity.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class OAuth2LoginHandlersTest {

    private static final Instant NOW = Instant.parse("2026-01-01T12:00:00Z");
    private static final String FRONTEND_URL = "http://localhost:5173/auth/callback";
    private static final String REFRESH_VALUE = "super-secret-refresh-value";

    private final RefreshTokenService refreshTokenService = mock(RefreshTokenService.class);
    private final AppFrontendProperties frontend = new AppFrontendProperties(FRONTEND_URL);
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();
    private final Logger rootLogger = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
    private OAuth2LoginSuccessHandler successHandler;
    private final OAuth2LoginFailureHandler failureHandler = new OAuth2LoginFailureHandler(frontend);

    @BeforeEach
    void setUp() {
        AppSecurityProperties properties = new AppSecurityProperties(
                "chama-o-dev", "unused", Duration.ofMinutes(15), Duration.ofDays(14), true);
        RefreshTokenCookies cookies = new RefreshTokenCookies(properties, Clock.fixed(NOW, ZoneOffset.UTC));
        successHandler = new OAuth2LoginSuccessHandler(refreshTokenService, cookies, frontend);
        logs.start();
        rootLogger.addAppender(logs);
    }

    @AfterEach
    void tearDown() {
        rootLogger.detachAppender(logs);
    }

    @Test
    void success_shouldIssueTheCookieInvalidateTheSessionAndRedirect() throws Exception {
        User user = new User(987L, "breno", "Breno", null);
        when(refreshTokenService.issue(user)).thenReturn(new IssuedToken(REFRESH_VALUE, NOW.plus(Duration.ofDays(14))));
        MockHttpSession session = new MockHttpSession();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();

        successHandler.onAuthenticationSuccess(request, response, githubLogin(user));

        assertThat(response.getRedirectedUrl()).isEqualTo(FRONTEND_URL).doesNotContain(REFRESH_VALUE);
        assertThat(response.getHeader(HttpHeaders.SET_COOKIE))
                .startsWith("refresh_token=" + REFRESH_VALUE)
                .contains("HttpOnly", "Secure", "SameSite=Lax", "Path=/api/auth");
        assertThat(session.isInvalid()).isTrue();
        assertThat(logs.list).noneMatch(event -> event.getFormattedMessage().contains(REFRESH_VALUE));
    }

    @Test
    void success_shouldWorkWithoutASession() throws Exception {
        User user = new User(987L, "breno", null, null);
        when(refreshTokenService.issue(user)).thenReturn(new IssuedToken(REFRESH_VALUE, NOW.plusSeconds(60)));
        MockHttpServletResponse response = new MockHttpServletResponse();

        successHandler.onAuthenticationSuccess(new MockHttpServletRequest(), response, githubLogin(user));

        assertThat(response.getRedirectedUrl()).isEqualTo(FRONTEND_URL);
    }

    @Test
    void success_shouldRefuseUnexpectedPrincipalsWithoutIssuingTokens() {
        Authentication other = new TestingAuthenticationToken("someone", "pw");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThatThrownBy(() -> successHandler.onAuthenticationSuccess(new MockHttpServletRequest(), response, other))
                .isInstanceOf(AuthenticationServiceException.class);

        verify(refreshTokenService, never()).issue(any());
        assertThat(response.getHeader(HttpHeaders.SET_COOKIE)).isNull();
    }

    @Test
    void failure_shouldRedirectToTheFrontendWithAGenericErrorAndNoCookie() throws Exception {
        MockHttpSession session = new MockHttpSession();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();

        failureHandler.onAuthenticationFailure(request, response,
                new OAuth2AuthenticationException(new OAuth2Error("access_denied", "detail that must not leak", null)));

        assertThat(response.getRedirectedUrl()).isEqualTo(FRONTEND_URL + "?error=login_failed");
        assertThat(response.getHeader(HttpHeaders.SET_COOKIE)).isNull();
        assertThat(session.isInvalid()).isTrue();
        verifyNoInteractions(refreshTokenService);
    }

    private static Authentication githubLogin(User user) {
        GitHubLoginUser principal = new GitHubLoginUser(user, Map.of("login", user.getUsername()));
        return new OAuth2AuthenticationToken(principal, principal.getAuthorities(), "github");
    }
}
