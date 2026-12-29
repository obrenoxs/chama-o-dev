package io.github.obrenoxs.chamaodev.profile.service;

import io.github.obrenoxs.chamaodev.profile.dto.ProfileResponse;
import io.github.obrenoxs.chamaodev.progress.dto.CompletedSummaryResponse;
import io.github.obrenoxs.chamaodev.progress.dto.CompletedTicketResponse;
import io.github.obrenoxs.chamaodev.progress.enums.CiStatus;
import io.github.obrenoxs.chamaodev.progress.service.ProgressService;
import io.github.obrenoxs.chamaodev.shared.exception.BusinessException;
import io.github.obrenoxs.chamaodev.ticket.enums.Difficulty;
import io.github.obrenoxs.chamaodev.ticket.enums.TicketType;
import io.github.obrenoxs.chamaodev.user.dto.UserSummaryResponse;
import io.github.obrenoxs.chamaodev.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProfileServiceTest {

    @Mock
    private UserService userService;
    @Mock
    private ProgressService progressService;
    @InjectMocks
    private ProfileService profileService;

    @Test
    void getProfile_shouldAssembleTheProfileFromUserAndProgress() {
        when(userService.findByUsername("Breno")).thenReturn(new UserSummaryResponse(42L, "breno", "Breno", "https://avatar/1"));
        Map<Difficulty, Long> byDifficulty = new EnumMap<>(Difficulty.class);
        byDifficulty.put(Difficulty.EASY, 1L);
        byDifficulty.put(Difficulty.MEDIUM, 0L);
        byDifficulty.put(Difficulty.HARD, 0L);
        Map<TicketType, Long> byType = new EnumMap<>(TicketType.class);
        byType.put(TicketType.FEATURE, 0L);
        byType.put(TicketType.BUG, 1L);
        CompletedTicketResponse done = new CompletedTicketResponse(1L, "Estorno", Difficulty.EASY, TicketType.BUG,
                List.of("jpa"), Instant.parse("2026-01-01T10:00:00Z"), Instant.parse("2026-01-01T11:00:00Z"), 3600,
                "https://github.com/breno/solution", CiStatus.PASSING);
        when(progressService.getCompletedSummary(42L))
                .thenReturn(new CompletedSummaryResponse(1, byDifficulty, byType, List.of("jpa"), List.of(done)));

        ProfileResponse profile = profileService.getProfile("Breno");

        assertThat(profile.username()).isEqualTo("breno");
        assertThat(profile.name()).isEqualTo("Breno");
        assertThat(profile.avatarUrl()).isEqualTo("https://avatar/1");
        assertThat(profile.stats().totalCompleted()).isEqualTo(1);
        assertThat(profile.stats().byDifficulty()).containsExactly(
                Map.entry("EASY", 1L), Map.entry("MEDIUM", 0L), Map.entry("HARD", 0L));
        assertThat(profile.stats().byType()).containsExactly(Map.entry("FEATURE", 0L), Map.entry("BUG", 1L));
        assertThat(profile.stats().tags()).containsExactly("jpa");
        assertThat(profile.history()).hasSize(1);
        assertThat(profile.history().get(0).difficulty()).isEqualTo("EASY");
        assertThat(profile.history().get(0).type()).isEqualTo("BUG");
        assertThat(profile.history().get(0).durationSeconds()).isEqualTo(3600);
        assertThat(profile.history().get(0).ciStatus()).isEqualTo(CiStatus.PASSING);
    }

    @Test
    void getProfile_shouldPropagateTheNotFoundAndNeverQueryProgress() {
        when(userService.findByUsername("ninguem")).thenThrow(
                new BusinessException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Este perfil não existe"));

        assertThatThrownBy(() -> profileService.getProfile("ninguem"))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(ex.getCode()).isEqualTo("USER_NOT_FOUND");
                });
        verifyNoInteractions(progressService);
    }

    @Test
    void getProfile_shouldReturnEmptyListsForAUserWithoutCompletions() {
        when(userService.findByUsername("novato")).thenReturn(new UserSummaryResponse(7L, "novato", null, null));
        when(progressService.getCompletedSummary(7L))
                .thenReturn(new CompletedSummaryResponse(0, new EnumMap<>(Difficulty.class), new EnumMap<>(TicketType.class),
                        List.of(), List.of()));

        ProfileResponse profile = profileService.getProfile("novato");

        assertThat(profile.stats().totalCompleted()).isZero();
        assertThat(profile.stats().tags()).isEmpty();
        assertThat(profile.history()).isEmpty();
        assertThat(profile.name()).isNull();
    }
}
