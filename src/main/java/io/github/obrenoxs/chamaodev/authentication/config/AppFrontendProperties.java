package io.github.obrenoxs.chamaodev.authentication.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.frontend")
public record AppFrontendProperties(@NotBlank String redirectUrl) {
}