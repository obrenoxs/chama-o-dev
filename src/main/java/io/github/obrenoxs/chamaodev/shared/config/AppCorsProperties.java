package io.github.obrenoxs.chamaodev.shared.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Validated
@ConfigurationProperties("app.cors")
public record AppCorsProperties(
        List<@NotBlank @Pattern(regexp = "^https?://[A-Za-z0-9.-]+(:[0-9]{1,5})?$",
                message = "must be an exact origin (scheme://host[:port]), without path or wildcard") String> allowedOrigins) {

    public AppCorsProperties {
        allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
    }

    public boolean enabled() {
        return !allowedOrigins.isEmpty();
    }
}
