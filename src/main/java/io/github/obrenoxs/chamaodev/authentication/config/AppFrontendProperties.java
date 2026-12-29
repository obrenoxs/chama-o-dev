package io.github.obrenoxs.chamaodev.authentication.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.frontend")
public record AppFrontendProperties(
        @NotBlank
        @Pattern(regexp = "^https?://[^\\s${}]+$",
                message = "must be an http(s) URL (an unresolved ${VARIABLE} is not accepted)")
        String redirectUrl) {
}
