package io.github.obrenoxs.chamaodev.authentication.service;

import io.github.obrenoxs.chamaodev.shared.security.AuthenticatedUser;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuthenticatedUserJwtConverterTest {

    private final AuthenticatedUserJwtConverter converter = new AuthenticatedUserJwtConverter();

    @Test
    void convert_shouldExposeTheAuthenticatedUserAsPrincipal() {
        AbstractAuthenticationToken token = converter.convert(jwt(Map.of("sub", "42", "username", "breno")));

        assertThat(token.isAuthenticated()).isTrue();
        assertThat(token.getPrincipal()).isEqualTo(new AuthenticatedUser(42L, "breno"));
        assertThat(token.getAuthorities()).isEmpty();
    }

    @Test
    void convert_shouldRejectNonNumericSubject() {
        assertThatThrownBy(() -> converter.convert(jwt(Map.of("sub", "abc", "username", "breno"))))
                .isInstanceOf(InvalidBearerTokenException.class);
    }

    @Test
    void convert_shouldRejectMissingSubject() {
        assertThatThrownBy(() -> converter.convert(jwt(Map.of("username", "breno"))))
                .isInstanceOf(InvalidBearerTokenException.class);
    }

    @Test
    void convert_shouldRejectMissingOrBlankUsername() {
        assertThatThrownBy(() -> converter.convert(jwt(Map.of("sub", "42"))))
                .isInstanceOf(InvalidBearerTokenException.class);
        assertThatThrownBy(() -> converter.convert(jwt(Map.of("sub", "42", "username", " "))))
                .isInstanceOf(InvalidBearerTokenException.class);
    }

    private static Jwt jwt(Map<String, Object> claims) {
        return Jwt.withTokenValue("token").header("alg", "HS256").claims(c -> c.putAll(claims))
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build();
    }
}
