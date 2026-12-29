package io.github.obrenoxs.chamaodev.progress.repository;

import io.github.obrenoxs.chamaodev.ticket.enums.TicketType;

public record TypeCount(TicketType type, long total) {
}
