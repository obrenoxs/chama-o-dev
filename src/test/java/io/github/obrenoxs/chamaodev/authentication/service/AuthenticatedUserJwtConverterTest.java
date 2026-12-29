package io.github.obrenoxs.chamaodev.authentication.service;

import io.github.obrenoxs.chamaodev.shared.security.AuthenticatedUser;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;

import java.time.Instant;
import java.util.List;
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

    @Test
    void convert_shouldTurnTheMaintainerRoleIntoAnAuthority() {
        AbstractAuthenticationToken token = converter.convert(
                jwt(Map.of("sub", "42", "username", "breno", "roles", List.of("MAINTAINER"))));

        assertThat(token.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_MAINTAINER");
    }

    @Test
    void convert_shouldIgnoreUnknownRolesSoATokenCannotInventAuthorities() {
        AbstractAuthenticationToken token = converter.convert(
                jwt(Map.of("sub", "42", "username", "breno", "roles", List.of("ADMIN", "ROLE_MAINTAINER", "maintainer"))));

        assertThat(token.getAuthorities()).isEmpty();
    }

    @Test
    void convert_shouldGiveNoAuthorityForAnEmptyRolesClaim() {
        assertThat(converter.convert(jwt(Map.of("sub", "42", "username", "breno", "roles", List.of()))).getAuthorities())
                .isEmpty();
    }

    @Test
    void convert_shouldGrantNothingForAMalformedRolesClaim() {
        AbstractAuthenticationToken token = converter.convert(
                jwt(Map.of("sub", "42", "username", "breno", "roles", Map.of("MAINTAINER", "true"))));

        assertThat(token.getAuthorities()).isEmpty();
    }

    private static Jwt jwt(Map<String, Object> claims) {
        return Jwt.withTokenValue("token").header("alg", "HS256").claims(c -> c.putAll(claims))
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build();
    }
}
