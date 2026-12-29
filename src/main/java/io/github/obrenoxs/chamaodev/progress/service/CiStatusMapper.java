package io.github.obrenoxs.chamaodev.progress.service;

import io.github.obrenoxs.chamaodev.github.dto.GitHubWorkflowRun;
import io.github.obrenoxs.chamaodev.progress.enums.CiStatus;

import java.util.Optional;

final class CiStatusMapper {

    private CiStatusMapper() {
    }

    static CiStatus map(Optional<GitHubWorkflowRun> run) {
        String conclusion = run.map(GitHubWorkflowRun::conclusion).orElse(null);
        if (conclusion == null) {
            return CiStatus.UNAVAILABLE;
        }
        return switch (conclusion) {
            case "success" -> CiStatus.PASSING;
            case "failure", "timed_out", "startup_failure" -> CiStatus.FAILING;
            default -> CiStatus.UNAVAILABLE;
        };
    }
}
