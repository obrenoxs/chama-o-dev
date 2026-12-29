package io.github.obrenoxs.chamaodev.progress.service;

import io.github.obrenoxs.chamaodev.github.exception.GitHubUnavailableException;
import io.github.obrenoxs.chamaodev.github.exception.InvalidRepositoryUrlException;
import io.github.obrenoxs.chamaodev.github.exception.RepositoryNotFoundException;
import io.github.obrenoxs.chamaodev.shared.exception.BusinessException;
import org.springframework.http.HttpStatus;

final class GitHubErrorTranslator {

    private GitHubErrorTranslator() {
    }

    static BusinessException translate(RuntimeException error) {
        return switch (error) {
            case InvalidRepositoryUrlException e ->
                    new BusinessException(HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_REPOSITORY_URL", e.getMessage());
            case RepositoryNotFoundException e ->
                    new BusinessException(HttpStatus.UNPROCESSABLE_ENTITY, "REPOSITORY_NOT_FOUND_OR_PRIVATE",
                            "O repositório não existe ou é privado. Ele precisa ser público.");
            case GitHubUnavailableException e ->
                    new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "GITHUB_UNAVAILABLE",
                            "Não foi possível consultar o GitHub agora. Tente novamente em instantes.");
            default -> throw error;
        };
    }
}
