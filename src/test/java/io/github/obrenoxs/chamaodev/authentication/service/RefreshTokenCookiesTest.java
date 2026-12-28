package io.github.obrenoxs.chamaodev.authentication.service;

import io.github.obrenoxs.chamaodev.authentication.config.AppSecurityProperties;
import io.github.obrenoxs.chamaodev.authentication.service.RefreshTokenService.IssuedToken;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseCookie;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class RefreshTokenCookiesTest {

    private final Instant now = Instant.parse("2026-01-01T12:00:00Z");

    @Test
    void create_shouldSetAllSecurityAttributes() {
        ResponseCookie cookie = cookiesWith(true).create(new IssuedToken("abc", now.plus(Duration.ofDays(14))));

        assertThat(cookie.getName()).isEqualTo("refresh_token");
        assertThat(cookie.getValue()).isEqualTo("abc");
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.isSecure()).isTrue();
        assertThat(cookie.getSameSite()).isEqualTo("Lax");
        assertThat(cookie.getPath()).isEqualTo("/api/auth");
        assertThat(cookie.getMaxAge()).isEqualTo(Duration.ofDays(14));
    }

    @Test
    void create_shouldFollowTheSecureProperty() {
        ResponseCookie cookie = cookiesWith(false).create(new IssuedToken("abc", now.plusSeconds(60)));

        assertThat(cookie.isSecure()).isFalse();
    }

    @Test
    void create_shouldNeverUseANegativeMaxAge() {
        ResponseCookie cookie = cookiesWith(true).create(new IssuedToken("abc", now.minusSeconds(5)));

        assertThat(cookie.getMaxAge()).isEqualTo(Duration.ZERO);
    }

    @Test
    void clear_shouldExpireTheCookieKeepingTheSamePathAndFlags() {
        ResponseCookie cookie = cookiesWith(true).clear();

        assertThat(cookie.getValue()).isEmpty();
        assertThat(cookie.getMaxAge()).isEqualTo(Duration.ZERO);
        assertThat(cookie.getPath()).isEqualTo("/api/auth");
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.isSecure()).isTrue();
        assertThat(cookie.getSameSite()).isEqualTo("Lax");
    }

    private RefreshTokenCookies cookiesWith(boolean secure) {
        AppSecurityProperties properties = new AppSecurityProperties(
                "chama-o-dev", "unused", Duration.ofMinutes(15), Duration.ofDays(14), secure);
        return new RefreshTokenCookies(properties, Clock.fixed(now, ZoneOffset.UTC));
    }
}
