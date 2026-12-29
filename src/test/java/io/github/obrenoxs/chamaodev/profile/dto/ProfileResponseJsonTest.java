package io.github.obrenoxs.chamaodev.profile.dto;

import io.github.obrenoxs.chamaodev.progress.enums.CiStatus;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ProfileResponseJsonTest {

    @Test
    void publicProfile_shouldExposeOnlyTheAgreedFields() {
        ProfileTicketResponse ticket = new ProfileTicketResponse(1L, "Estorno", "EASY", "BUG", List.of("jpa"),
                Instant.parse("2026-01-01T10:00:00Z"), Instant.parse("2026-01-01T11:00:00Z"), 3600,
                "https://github.com/breno/solution", CiStatus.PASSING);
        ProfileResponse profile = new ProfileResponse("breno", "Breno", "https://avatar/1",
                new ProfileStatsResponse(1, Map.of("EASY", 1L), Map.of("BUG", 1L), List.of("jpa")), List.of(ticket));

        JsonNode json = JsonMapper.builder().build().valueToTree(profile);

        assertThat(fieldNames(json)).containsExactlyInAnyOrder("username", "name", "avatarUrl", "stats", "history");
        assertThat(fieldNames(json.get("stats")))
                .containsExactlyInAnyOrder("totalCompleted", "byDifficulty", "byType", "tags");
        assertThat(fieldNames(json.get("history").get(0))).containsExactlyInAnyOrder("ticketId", "title", "difficulty",
                "type", "tags", "startedAt", "completedAt", "durationSeconds", "solutionUrl", "ciStatus");
        assertThat(json.get("history").get(0).get("ciStatus").asString()).isEqualTo("PASSING");
        assertThat(json.has("id")).isFalse();
        assertThat(json.has("githubId")).isFalse();
    }

    private static List<String> fieldNames(JsonNode node) {
        List<String> names = new ArrayList<>();
        node.propertyNames().forEach(names::add);
        return names;
    }
}
