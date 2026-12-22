package io.github.obrenoxs.chamaodev.github.dto;

import io.github.obrenoxs.chamaodev.github.exception.InvalidRepositoryUrlException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GitHubRepositoryRefTest {

    @ParameterizedTest(name = "{0} -> {1}/{2}")
    @CsvSource({
            "https://github.com/obrenoxs/chamado-001, obrenoxs, chamado-001",
            "https://github.com/obrenoxs/chamado-001/, obrenoxs, chamado-001",
            "https://github.com/obrenoxs/chamado-001.git, obrenoxs, chamado-001",
            "https://github.com/obrenoxs/chamado-001.git/, obrenoxs, chamado-001",
            "https://github.com/obrenoxs/chamado-001.GIT, obrenoxs, chamado-001",
            "https://github.com/Owner/Meu.Repo, Owner, Meu.Repo",
            "https://github.com/a/meu.repo.git, a, meu.repo",
            "https://github.com/a/.github, a, .github",
            "https://github.com/a/my_repo, a, my_repo",
            "HTTPS://GITHUB.COM/A/B, A, B"
    })
    void parse_shouldAcceptValidUrls(String url, String expectedOwner, String expectedRepo) {
        GitHubRepositoryRef ref = GitHubRepositoryRef.parse(url);

        assertThat(ref.owner()).isEqualTo(expectedOwner);
        assertThat(ref.repo()).isEqualTo(expectedRepo);
    }

    @Test
    void parse_shouldIgnoreWhitespaceAroundUrl() {
        GitHubRepositoryRef ref = GitHubRepositoryRef.parse("  https://github.com/obrenoxs/chamado-001\n");

        assertThat(ref).isEqualTo(new GitHubRepositoryRef("obrenoxs", "chamado-001"));
    }

    @ParameterizedTest(name = "[{index}] \"{0}\"")
    @NullAndEmptySource
    @ValueSource(strings = {
            "   ",
            "http://github.com/a/b",
            "https://gitlab.com/a/b",
            "https://github.com.evil.com/a/b",
            "https://github.com@evil.com/a/b",
            "https://github.com",
            "https://github.com/",
            "https://github.com/a",
            "https://github.com/a/",
            "https://github.com/a/b/tree/main",
            "https://github.com/a/b/pull/1",
            "https://github.com/a/b?tab=readme",
            "https://github.com/a/b#readme",
            "https://github.com:443/a/b",
            "https://github.com/a/b c",
            "https://github.com/a_b/c",
            "https://github.com/a$/c",
            "https://github.com/a/b$c",
            "https://github.com/a/b%2Fc",
            "https://github.com/a/b//",
            "https://github.com/a/.git",
            "https://github.com/a/.",
            "https://github.com/a/..",
            "https://github.com/a/..git",
            "github.com/a/b"
    })
    void parse_shouldRejectInvalidUrls(String url) {
        assertThatThrownBy(() -> GitHubRepositoryRef.parse(url))
                .isInstanceOf(InvalidRepositoryUrlException.class);
    }

    @Test
    void parse_shouldAcceptOwnerAndRepoAtMaximumLength() {
        String owner = "a".repeat(39);
        String repo = "b".repeat(100);

        GitHubRepositoryRef ref = GitHubRepositoryRef.parse("https://github.com/" + owner + "/" + repo);

        assertThat(ref).isEqualTo(new GitHubRepositoryRef(owner, repo));
    }

    @Test
    void parse_shouldRejectOwnerLongerThanLimit() {
        String url = "https://github.com/" + "a".repeat(40) + "/repo";

        assertThatThrownBy(() -> GitHubRepositoryRef.parse(url))
                .isInstanceOf(InvalidRepositoryUrlException.class);
    }

    @Test
    void parse_shouldRejectRepoLongerThanLimit() {
        String url = "https://github.com/owner/" + "b".repeat(101);

        assertThatThrownBy(() -> GitHubRepositoryRef.parse(url))
                .isInstanceOf(InvalidRepositoryUrlException.class);
    }
}