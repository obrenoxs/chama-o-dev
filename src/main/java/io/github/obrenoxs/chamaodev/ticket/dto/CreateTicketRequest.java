package io.github.obrenoxs.chamaodev.ticket.dto;

import io.github.obrenoxs.chamaodev.ticket.enums.Difficulty;
import io.github.obrenoxs.chamaodev.ticket.enums.TicketType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateTicketRequest(
        @NotNull @Positive Long id,
        @NotBlank @Size(max = 150) String title,
        @NotBlank @Size(max = 500) String shortDescription,
        @NotNull TicketType type,
        @NotNull Difficulty difficulty,
        @NotBlank @Pattern(regexp = "^https://github\\.com/[A-Za-z0-9-]{1,39}/[A-Za-z0-9._-]{1,100}$")
        String templateRepositoryUrl,
        @Size(max = 10) List<@NotBlank @Size(max = 50) @Pattern(regexp = "[a-z0-9-]+") String> tags
) {
}
