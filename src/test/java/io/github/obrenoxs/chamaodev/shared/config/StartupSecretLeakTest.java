package io.github.obrenoxs.chamaodev.shared.config;

import io.github.obrenoxs.chamaodev.authentication.config.AppSecurityProperties;
import io.github.obrenoxs.chamaodev.github.config.GitHubApiProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** A wrong secret must stop the startup naming the variable, and the failure report must not show the value. */
@ExtendWith(OutputCaptureExtension.class)
class StartupSecretLeakTest {

    @Configuration
    @EnableConfigurationProperties(GitHubApiProperties.class)
    static class GitHubOnly {
    }

    @Configuration
    @EnableConfigurationProperties(AppSecurityProperties.class)
    static class SecurityOnly {
    }

    private static void start(Class<?> config, String... arguments) {
        SpringApplication application = new SpringApplication(config);
        application.setWebApplicationType(WebApplicationType.NONE);
        application.run(arguments).close();
    }

    @ParameterizedTest
    @ValueSource(strings = {"FAKE-TOKEN\nSECOND-HALF", "FAKE-TOKEN SECOND-HALF", "FAKE-TOKEN\u00a0SECOND-HALF",
            "FAKE-TOKEN\u200bSECOND-HALF"})
    void gitHubTokenWithInvalidCharacters_shouldStopTheStartupWithoutPrintingIt(String token, CapturedOutput output) {
        assertThatThrownBy(() -> start(GitHubOnly.class,
                "--github.api.base-url=https://api.github.invalid",
                "--github.api.connect-timeout=1s",
                "--github.api.read-timeout=1s",
                "--github.api.workflow-file=ci.yml",
                "--github.api.token=" + token))
                .hasStackTraceContaining("GITHUB_API_TOKEN");

        assertThat(output.getAll()).contains("GITHUB_API_TOKEN")
                .doesNotContain("FAKE-TOKEN").doesNotContain("SECOND-HALF");
    }

    @Test
    void invalidJwtSecret_shouldStopTheStartupWithoutPrintingIt(CapturedOutput output) {
        assertThatThrownBy(() -> start(SecurityOnly.class,
                "--app.security.issuer=test",
                "--app.security.access-token-ttl=15m",
                "--app.security.refresh-token-ttl=14d",
                "--app.security.jwt-secret=FAKE-JWT-SECRET\nSECOND-HALF"))
                .hasStackTraceContaining("jwt-secret");

        assertThat(output.getAll()).contains("jwt-secret")
                .doesNotContain("FAKE-JWT-SECRET").doesNotContain("SECOND-HALF");
    }

    @Test
    void databaseUrlWithCredentials_shouldStopTheStartupWithoutPrintingThem(CapturedOutput output) {
        assertThatThrownBy(() -> start(DatabaseUrlGuard.class,
                "--spring.datasource.url=jdbc:postgresql://someone:FAKE-DB-PASSWORD@db.invalid:5432/x"))
                .hasMessageContaining("DB_URL");

        assertThat(output.getAll()).contains("DB_PASSWORD").doesNotContain("FAKE-DB-PASSWORD");
    }

    @Test
    void databaseUrlWithoutCredentials_shouldBeAccepted() {
        start(DatabaseUrlGuard.class, "--spring.datasource.url=jdbc:postgresql://db.invalid:5432/x");
    }
}
