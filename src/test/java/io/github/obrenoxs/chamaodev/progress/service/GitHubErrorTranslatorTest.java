package io.github.obrenoxs.chamaodev.progress.service;

import io.github.obrenoxs.chamaodev.github.exception.GitHubUnavailableException;
import io.github.obrenoxs.chamaodev.github.exception.InvalidRepositoryUrlException;
import io.github.obrenoxs.chamaodev.github.exception.RepositoryNotFoundException;
import io.github.obrenoxs.chamaodev.shared.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GitHubErrorTranslatorTest {

    @Test
    void invalidUrl_shouldBecome422WithTheExplanationOfTheModule() {
        BusinessException result = GitHubErrorTranslator.translate(new InvalidRepositoryUrlException("Formato inválido"));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(result.getCode()).isEqualTo("INVALID_REPOSITORY_URL");
        assertThat(result.getMessage()).isEqualTo("Formato inválido");
    }

    @Test
    void notFound_shouldBecome422WithoutLeakingTechnicalDetails() {
        BusinessException result = GitHubErrorTranslator.translate(new RepositoryNotFoundException("404 de api.github.com"));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(result.getCode()).isEqualTo("REPOSITORY_NOT_FOUND_OR_PRIVATE");
        assertThat(result.getMessage()).doesNotContain("api.github.com");
    }

    @Test
    void unavailable_shouldBecome503WithoutLeakingTechnicalDetails() {
        BusinessException result = GitHubErrorTranslator.translate(
                new GitHubUnavailableException("timeout em https://api.github.com/repos/x/y"));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(result.getCode()).isEqualTo("GITHUB_UNAVAILABLE");
        assertThat(result.getMessage()).doesNotContain("api.github.com");
    }

    @Test
    void unknownErrors_shouldBeRethrownUntouched() {
        IllegalStateException unexpected = new IllegalStateException("bug");

        assertThatThrownBy(() -> GitHubErrorTranslator.translate(unexpected)).isSameAs(unexpected);
    }
}
