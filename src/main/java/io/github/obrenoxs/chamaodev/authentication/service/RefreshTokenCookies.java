package io.github.obrenoxs.chamaodev.authentication.service;

import io.github.obrenoxs.chamaodev.authentication.config.AppSecurityProperties;
import io.github.obrenoxs.chamaodev.authentication.service.RefreshTokenService.IssuedToken;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;

@Component
public class RefreshTokenCookies {

    public static final String NAME = "refresh_token";
    private static final String PATH = "/api/auth";

    private final AppSecurityProperties properties;
    private final Clock clock;

    public RefreshTokenCookies(AppSecurityProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    public ResponseCookie create(IssuedToken token) {
        Duration maxAge = Duration.between(clock.instant(), token.expiresAt());
        return base(token.value(), maxAge.isNegative() ? Duration.ZERO : maxAge);
    }

    public ResponseCookie clear() {
        return base("", Duration.ZERO);
    }

    private ResponseCookie base(String value, Duration maxAge) {
        return ResponseCookie.from(NAME, value)
                .httpOnly(true)
                .secure(properties.cookieSecure())
                .sameSite("Lax")
                .path(PATH)
                .maxAge(maxAge)
                .build();
    }
}
