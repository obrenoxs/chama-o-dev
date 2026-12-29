package io.github.obrenoxs.chamaodev.progress.service;

import io.github.obrenoxs.chamaodev.github.dto.GitHubRepositoryInfo;
import io.github.obrenoxs.chamaodev.github.dto.GitHubRepositoryRef;
import io.github.obrenoxs.chamaodev.github.exception.GitHubUnavailableException;
import io.github.obrenoxs.chamaodev.github.exception.RepositoryNotFoundException;
import io.github.obrenoxs.chamaodev.github.service.GitHubService;
import io.github.obrenoxs.chamaodev.progress.service.SolutionValidator.ValidatedSolution;
import io.github.obrenoxs.chamaodev.shared.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SolutionValidatorTest {

    private static final String TEMPLATE_URL = "https://github.com/chama-o-dev/chamado-001";
    private static final String SOLUTION_URL = "https://github.com/breno/chamado-001";
    private static final GitHubRepositoryRef SOLUTION_REF = new GitHubRepositoryRef("breno", "chamado-001");

    private final GitHubService gitHubService = mock(GitHubService.class);
    private final SolutionValidator validator = new SolutionValidator(gitHubService);

    @Test
    void validate_shouldAcceptARepositoryCreatedFromTheTemplate() {
        when(gitHubService.getRepository(SOLUTION_REF)).thenReturn(info(false, "chama-o-dev/chamado-001"));

        ValidatedSolution result = validator.validate(SOLUTION_URL, TEMPLATE_URL);

        assertThat(result.normalizedUrl()).isEqualTo(SOLUTION_URL);
        assertThat(result.ref()).isEqualTo(SOLUTION_REF);
        assertThat(result.defaultBranch()).isEqualTo("main");
    }

    @Test
    void validate_shouldNormalizeTheLinkRemovingGitSuffixTrailingSlashAndSpaces() {
        when(gitHubService.getRepository(SOLUTION_REF)).thenReturn(info(false, "chama-o-dev/chamado-001"));

        assertThat(validator.validate("  https://github.com/breno/chamado-001.git  ", TEMPLATE_URL).normalizedUrl())
                .isEqualTo(SOLUTION_URL);
        assertThat(validator.validate("https://github.com/breno/chamado-001/", TEMPLATE_URL).normalizedUrl())
                .isEqualTo(SOLUTION_URL);
    }

    @Test
    void validate_shouldCompareTheTemplateIgnoringCase() {
        when(gitHubService.getRepository(SOLUTION_REF)).thenReturn(info(false, "Chama-O-Dev/CHAMADO-001"));

        assertThat(validator.validate(SOLUTION_URL, TEMPLATE_URL).normalizedUrl()).isEqualTo(SOLUTION_URL);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "   ",
            "http://github.com/breno/chamado-001",
            "https://gitlab.com/breno/chamado-001",
            "https://github.com.evil.com/breno/chamado-001",
            "https://evil.com/https://github.com/breno/chamado-001",
            "https://github.com/breno/chamado-001/tree/main",
            "https://github.com/breno/chamado-001/pull/3",
            "https://github.com/breno",
            "github.com/breno/chamado-001",
            "javascript:alert(1)"
    })
    void validate_shouldRejectInvalidLinksWithoutCallingGitHub(String url) {
        assertThatThrownBy(() -> validator.validate(url, TEMPLATE_URL))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
                    assertThat(ex.getCode()).isEqualTo("INVALID_REPOSITORY_URL");
                });
        verifyNoInteractions(gitHubService);
    }

    @Test
    void validate_shouldRejectPrivateRepositories() {
        when(gitHubService.getRepository(SOLUTION_REF)).thenReturn(info(true, "chama-o-dev/chamado-001"));

        assertThatThrownBy(() -> validator.validate(SOLUTION_URL, TEMPLATE_URL))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
                    assertThat(ex.getCode()).isEqualTo("REPOSITORY_NOT_FOUND_OR_PRIVATE");
                });
    }

    @Test
    void validate_shouldTreatAGitHub404LikeAPrivateRepository() {
        when(gitHubService.getRepository(SOLUTION_REF)).thenThrow(new RepositoryNotFoundException("404"));

        assertThatThrownBy(() -> validator.validate(SOLUTION_URL, TEMPLATE_URL))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
                    assertThat(ex.getCode()).isEqualTo("REPOSITORY_NOT_FOUND_OR_PRIVATE");
                });
    }

    @Test
    void validate_shouldRejectARepositoryFromAnotherTemplate() {
        when(gitHubService.getRepository(SOLUTION_REF)).thenReturn(info(false, "chama-o-dev/chamado-002"));

        assertThatThrownBy(() -> validator.validate(SOLUTION_URL, TEMPLATE_URL))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
                    assertThat(ex.getCode()).isEqualTo("REPOSITORY_NOT_FROM_TEMPLATE");
                });
    }

    @Test
    void validate_shouldRejectARepositoryNotCreatedFromAnyTemplate() {
        when(gitHubService.getRepository(SOLUTION_REF)).thenReturn(info(false, null));

        assertThatThrownBy(() -> validator.validate(SOLUTION_URL, TEMPLATE_URL))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo("REPOSITORY_NOT_FROM_TEMPLATE"));
    }

    @Test
    void validate_shouldAnswer503WhenGitHubIsDown() {
        when(gitHubService.getRepository(SOLUTION_REF)).thenThrow(new GitHubUnavailableException("timeout"));

        assertThatThrownBy(() -> validator.validate(SOLUTION_URL, TEMPLATE_URL))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                    assertThat(ex.getCode()).isEqualTo("GITHUB_UNAVAILABLE");
                });
    }

    @Test
    void validate_shouldTreatAnInvalidTemplateUrlOfTheTicketAsADataBugNotAnUserError() {
        when(gitHubService.getRepository(SOLUTION_REF)).thenReturn(info(false, "chama-o-dev/chamado-001"));

        assertThatThrownBy(() -> validator.validate(SOLUTION_URL, "not-a-url"))
                .isInstanceOf(IllegalStateException.class);
    }

    private static GitHubRepositoryInfo info(boolean isPrivate, String templateFullName) {
        return new GitHubRepositoryInfo("breno/chamado-001", isPrivate, "main", templateFullName, false);
    }
}
