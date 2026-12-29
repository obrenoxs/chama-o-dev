package io.github.obrenoxs.chamaodev.authentication.service;

import io.github.obrenoxs.chamaodev.authentication.config.AppSecurityProperties;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String ISSUER = "chama-o-dev";
    private static final Duration ACCESS_TTL = Duration.ofMinutes(15);

    private final Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
    private final JwtService service = serviceWith(secret(1), ISSUER, Clock.fixed(now, ZoneOffset.UTC));

    @Test
    void generateAccessToken_shouldContainExpectedClaims() {
        String token = service.generateAccessToken(42L, "breno");

        Jwt jwt = service.decoder().decode(token);

        assertThat(jwt.getSubject()).isEqualTo("42");
        assertThat(jwt.getClaimAsString("username")).isEqualTo("breno");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo(ISSUER);
        assertThat(jwt.getIssuedAt()).isEqualTo(now);
        assertThat(jwt.getExpiresAt()).isEqualTo(now.plus(ACCESS_TTL));
    }

    @Test
    void generateAccessToken_shouldCarryAnEmptyRolesClaimByDefault() {
        Jwt jwt = service.decoder().decode(service.generateAccessToken(42L, "breno"));

        assertThat(jwt.getClaimAsStringList("roles")).isEmpty();
    }

    @Test
    void generateAccessToken_shouldCarryTheRolesGiven() {
        Jwt jwt = service.decoder().decode(service.generateAccessToken(42L, "breno", List.of("MAINTAINER")));

        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("MAINTAINER");
        assertThat(jwt.getSubject()).isEqualTo("42");
        assertThat(jwt.getClaimAsString("username")).isEqualTo("breno");
    }

    @Test
    void generateAccessToken_shouldSignWithHs256() {
        Jwt jwt = service.decoder().decode(service.generateAccessToken(42L, "breno"));

        assertThat(jwt.getHeaders().get("alg").toString()).isEqualTo("HS256");
    }

    @Test
    void decode_shouldRejectExpiredToken() {
        Clock anHourAgo = Clock.fixed(now.minus(Duration.ofHours(1)), ZoneOffset.UTC);
        String token = serviceWith(secret(1), ISSUER, anHourAgo).generateAccessToken(42L, "breno");

        assertThatThrownBy(() -> service.decoder().decode(token))
                .isInstanceOf(JwtException.class)
                .hasMessageContaining("expired");
    }

    @Test
    void decode_shouldRejectTokenSignedWithAnotherKey() {
        String token = serviceWith(secret(2), ISSUER, Clock.fixed(now, ZoneOffset.UTC))
                .generateAccessToken(42L, "breno");

        assertThatThrownBy(() -> service.decoder().decode(token))
                .isInstanceOf(JwtException.class)
                .hasMessageContaining("signature");
    }

    @Test
    void decode_shouldRejectTokenWithTamperedPayload() {
        String[] parts = service.generateAccessToken(42L, "breno").split("\\.");
        String forgedPayload = base64Url("{\"sub\":\"1\",\"iss\":\"" + ISSUER + "\",\"exp\":9999999999}");
        String tampered = parts[0] + "." + forgedPayload + "." + parts[2];

        assertThatThrownBy(() -> service.decoder().decode(tampered))
                .isInstanceOf(JwtException.class)
                .hasMessageContaining("signature");
    }

    @Test
    void decode_shouldRejectTokenFromAnotherIssuer() {
        String token = serviceWith(secret(1), "someone-else", Clock.fixed(now, ZoneOffset.UTC))
                .generateAccessToken(42L, "breno");

        assertThatThrownBy(() -> service.decoder().decode(token))
                .isInstanceOf(JwtException.class)
                .hasMessageContaining("iss");
    }

    @Test
    void decode_shouldRejectUnsignedToken() {
        String unsigned = base64Url("{\"alg\":\"none\"}") + "."
                + base64Url("{\"sub\":\"1\",\"iss\":\"" + ISSUER + "\",\"exp\":9999999999}") + ".";

        assertThatThrownBy(() -> service.decoder().decode(unsigned))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void decode_shouldRejectGarbage() {
        assertThatThrownBy(() -> service.decoder().decode("not-a-jwt"))
                .isInstanceOf(JwtException.class);
    }

    private JwtService serviceWith(String secret, String issuer, Clock clock) {
        AppSecurityProperties properties =
                new AppSecurityProperties(issuer, secret, ACCESS_TTL, Duration.ofDays(14), true);
        return new JwtService(properties, clock);
    }

    private String secret(int fill) {
        byte[] bytes = new byte[32];
        Arrays.fill(bytes, (byte) fill);
        return Base64.getEncoder().encodeToString(bytes);
    }

    private String base64Url(String text) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }
}