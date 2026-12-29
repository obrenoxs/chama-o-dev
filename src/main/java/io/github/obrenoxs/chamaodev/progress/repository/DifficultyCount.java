package io.github.obrenoxs.chamaodev.progress.repository;

import io.github.obrenoxs.chamaodev.ticket.enums.Difficulty;

public record DifficultyCount(Difficulty difficulty, long total) {
}
