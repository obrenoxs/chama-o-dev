package io.github.obrenoxs.chamaodev.authentication.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.Base64;

@Validated
@ConfigurationProperties("app.security")
public record AppSecurityProperties(
        @NotBlank String issuer,
        @NotBlank String jwtSecret,
        @NotNull Duration accessTokenTtl,
        @NotNull Duration refreshTokenTtl,
        @DefaultValue("true") boolean cookieSecure) {

    private static final int MIN_SECRET_BYTES = 32;

    @AssertTrue(message = "app.security.jwt-secret must be Base64 and decode to at least 32 bytes")
    public boolean isJwtSecretValid() {
        try {
            return jwtSecret != null && Base64.getDecoder().decode(jwtSecret).length >= MIN_SECRET_BYTES;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public byte[] jwtSecretBytes() {
        return Base64.getDecoder().decode(jwtSecret);
    }

    @Override
    public String toString() {
        return "AppSecurityProperties[issuer=" + issuer
                + ", jwtSecret=***"
                + ", accessTokenTtl=" + accessTokenTtl
                + ", refreshTokenTtl=" + refreshTokenTtl
                + ", cookieSecure=" + cookieSecure + "]";
    }
}