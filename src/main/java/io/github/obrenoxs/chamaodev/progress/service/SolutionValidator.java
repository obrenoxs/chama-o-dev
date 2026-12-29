package io.github.obrenoxs.chamaodev.progress.service;

import io.github.obrenoxs.chamaodev.github.dto.GitHubRepositoryInfo;
import io.github.obrenoxs.chamaodev.github.dto.GitHubRepositoryRef;
import io.github.obrenoxs.chamaodev.github.exception.GitHubUnavailableException;
import io.github.obrenoxs.chamaodev.github.exception.InvalidRepositoryUrlException;
import io.github.obrenoxs.chamaodev.github.exception.RepositoryNotFoundException;
import io.github.obrenoxs.chamaodev.github.service.GitHubService;
import io.github.obrenoxs.chamaodev.shared.exception.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
class SolutionValidator {

    private final GitHubService gitHubService;

    SolutionValidator(GitHubService gitHubService) {
        this.gitHubService = gitHubService;
    }

    ValidatedSolution validate(String solutionUrl, String templateRepositoryUrl) {
        GitHubRepositoryRef ref = parse(solutionUrl);

        GitHubRepositoryInfo info = fetch(ref);
        if (info.isPrivate()) {
            throw GitHubErrorTranslator.translate(new RepositoryNotFoundException("Repository is private"));
        }
        if (!createdFromTemplate(info, templateRepositoryUrl)) {
            throw new BusinessException(HttpStatus.UNPROCESSABLE_ENTITY, "REPOSITORY_NOT_FROM_TEMPLATE",
                    "O repositório não foi criado a partir do template deste chamado.");
        }
        return new ValidatedSolution("https://github.com/" + ref.owner() + "/" + ref.repo(), ref, info.defaultBranch());
    }

    private GitHubRepositoryRef parse(String solutionUrl) {
        try {
            return GitHubRepositoryRef.parse(solutionUrl);
        } catch (InvalidRepositoryUrlException e) {
            throw GitHubErrorTranslator.translate(e);
        }
    }

    private GitHubRepositoryInfo fetch(GitHubRepositoryRef ref) {
        try {
            return gitHubService.getRepository(ref);
        } catch (RepositoryNotFoundException | GitHubUnavailableException e) {
            throw GitHubErrorTranslator.translate(e);
        }
    }

    private static boolean createdFromTemplate(GitHubRepositoryInfo info, String templateRepositoryUrl) {
        if (info.templateFullName() == null) {
            return false;
        }
        GitHubRepositoryRef template;
        try {
            template = GitHubRepositoryRef.parse(templateRepositoryUrl);
        } catch (InvalidRepositoryUrlException e) {
            throw new IllegalStateException("The ticket has an invalid template repository URL", e);
        }
        return info.templateFullName().equalsIgnoreCase(template.owner() + "/" + template.repo());
    }

    record ValidatedSolution(String normalizedUrl, GitHubRepositoryRef ref, String defaultBranch) {
    }
}
