package io.github.obrenoxs.chamaodev.github.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties("github.api")
public record GitHubApiProperties(
        @NotBlank String baseUrl,
        String token,
        @NotNull Duration connectTimeout,
        @NotNull Duration readTimeout,
        @NotBlank String workflowFile) {

    public GitHubApiProperties {
        token = token == null ? null : token.strip();
    }

    // A header the HTTP client refuses ends up, value included, in its exception message and so in the logs.
    // Validated as a boolean so that the startup failure report has no token to print.
    @AssertTrue(message = "github.api.token (GITHUB_API_TOKEN) has spaces, line breaks or other invalid "
            + "characters in the middle; copy the token again")
    public boolean isTokenValid() {
        return token == null || token.chars().allMatch(c -> c > ' ' && c < 127);
    }

    public boolean hasToken() {
        return token != null && !token.isBlank();
    }

    @Override
    public String toString() {
        return "GitHubApiProperties[baseUrl=" + baseUrl
                + ", token=" + (hasToken() ? "***" : "<none>")
                + ", connectTimeout=" + connectTimeout
                + ", readTimeout=" + readTimeout
                + ", workflowFile=" + workflowFile + "]";
    }
}