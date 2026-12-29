package io.github.obrenoxs.chamaodev.authentication.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Validated
@ConfigurationProperties("app.admin")
public record AppAdminProperties(List<@NotNull @Positive Long> githubIds) {

    public AppAdminProperties {
        githubIds = githubIds == null ? List.of() : List.copyOf(githubIds);
    }

    public boolean isMaintainer(Long githubId) {
        return githubId != null && githubIds.contains(githubId);
    }
}
