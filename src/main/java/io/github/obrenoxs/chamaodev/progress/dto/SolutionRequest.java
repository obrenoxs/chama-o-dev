package io.github.obrenoxs.chamaodev.progress.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SolutionRequest(@NotBlank @Size(max = 300) String solutionUrl) {
}
