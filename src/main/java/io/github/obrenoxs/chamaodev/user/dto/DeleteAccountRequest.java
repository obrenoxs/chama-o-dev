package io.github.obrenoxs.chamaodev.user.dto;

import jakarta.validation.constraints.NotBlank;

public record DeleteAccountRequest(@NotBlank String confirmUsername) {
}
