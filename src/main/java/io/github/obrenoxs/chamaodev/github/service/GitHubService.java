package io.github.obrenoxs.chamaodev.github.service;

import io.github.obrenoxs.chamaodev.github.client.GitHubClient;
import io.github.obrenoxs.chamaodev.github.dto.GitHubRepositoryInfo;
import io.github.obrenoxs.chamaodev.github.dto.GitHubRepositoryRef;
import io.github.obrenoxs.chamaodev.github.dto.GitHubWorkflowRun;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class GitHubService {

    private final GitHubClient client;

    public GitHubService(GitHubClient client) {
        this.client = client;
    }

    public GitHubRepositoryInfo getRepository(GitHubRepositoryRef ref) {
        return client.getRepository(ref);
    }

    public Optional<GitHubWorkflowRun> getLatestCompletedRun(GitHubRepositoryRef ref, String branch) {
        return client.getLatestCompletedRun(ref, branch);
    }
}