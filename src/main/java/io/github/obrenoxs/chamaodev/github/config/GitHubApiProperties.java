package io.github.obrenoxs.chamaodev.github.config;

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