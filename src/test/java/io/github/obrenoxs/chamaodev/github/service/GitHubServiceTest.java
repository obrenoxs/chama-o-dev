package io.github.obrenoxs.chamaodev.github.service;

import io.github.obrenoxs.chamaodev.github.client.GitHubClient;
import io.github.obrenoxs.chamaodev.github.dto.GitHubRepositoryInfo;
import io.github.obrenoxs.chamaodev.github.dto.GitHubRepositoryRef;
import io.github.obrenoxs.chamaodev.github.dto.GitHubWorkflowRun;
import io.github.obrenoxs.chamaodev.github.exception.GitHubUnavailableException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GitHubServiceTest {

    private final GitHubRepositoryRef ref = new GitHubRepositoryRef("aluno", "meu-chamado");

    @Mock
    private GitHubClient client;

    @InjectMocks
    private GitHubService service;

    @Test
    void getRepository_shouldReturnWhatTheClientReturns() {
        GitHubRepositoryInfo info = new GitHubRepositoryInfo("aluno/meu-chamado", false, "main", null, false);
        when(client.getRepository(ref)).thenReturn(info);

        assertThat(service.getRepository(ref)).isSameAs(info);
    }

    @Test
    void getLatestCompletedRun_shouldReturnWhatTheClientReturns() {
        Optional<GitHubWorkflowRun> run = Optional.of(new GitHubWorkflowRun("completed", "success"));
        when(client.getLatestCompletedRun(ref, "main")).thenReturn(run);

        assertThat(service.getLatestCompletedRun(ref, "main")).isSameAs(run);
    }

    @Test
    void getRepository_shouldPropagateClientExceptionsUnchanged() {
        GitHubUnavailableException error = new GitHubUnavailableException("GitHub down");
        when(client.getRepository(ref)).thenThrow(error);

        assertThatThrownBy(() -> service.getRepository(ref)).isSameAs(error);
    }
}