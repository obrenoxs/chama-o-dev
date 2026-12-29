package io.github.obrenoxs.chamaodev.progress.service;

import io.github.obrenoxs.chamaodev.github.dto.GitHubWorkflowRun;
import io.github.obrenoxs.chamaodev.progress.enums.CiStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class CiStatusMapperTest {

    @Test
    void success_shouldBePassing() {
        assertThat(map("success")).isEqualTo(CiStatus.PASSING);
    }

    @ParameterizedTest
    @ValueSource(strings = {"failure", "timed_out", "startup_failure"})
    void failureConclusions_shouldBeFailing(String conclusion) {
        assertThat(map(conclusion)).isEqualTo(CiStatus.FAILING);
    }

    @ParameterizedTest
    @ValueSource(strings = {"cancelled", "skipped", "neutral", "action_required", "stale", "unknown", "SUCCESS", " success", "Failure"})
    @NullAndEmptySource
    void anyOtherConclusion_shouldBeUnavailable(String conclusion) {
        assertThat(map(conclusion)).isEqualTo(CiStatus.UNAVAILABLE);
    }

    @Test
    void noRun_shouldBeUnavailable() {
        assertThat(CiStatusMapper.map(Optional.empty())).isEqualTo(CiStatus.UNAVAILABLE);
    }

    private static CiStatus map(String conclusion) {
        return CiStatusMapper.map(Optional.of(new GitHubWorkflowRun("completed", conclusion)));
    }
}
