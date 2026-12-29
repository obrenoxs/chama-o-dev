package io.github.obrenoxs.chamaodev.ticket.dto;

import jakarta.validation.constraints.NotNull;

public record ChangeTicketActiveRequest(@NotNull Boolean active) {
}
