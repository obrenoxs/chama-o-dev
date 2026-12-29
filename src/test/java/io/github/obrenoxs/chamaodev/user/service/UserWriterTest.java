package io.github.obrenoxs.chamaodev.user.service;

import io.github.obrenoxs.chamaodev.user.entity.User;
import io.github.obrenoxs.chamaodev.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class UserWriterTest {

    private static final Long GITHUB_ID = 987L;

    @Mock
    private UserRepository userRepository;

    private static final Instant NOW = Instant.parse("2026-03-01T10:00:00Z");

    private UserWriter userWriter;

    @BeforeEach
    void setUp() {
        userWriter = new UserWriter(userRepository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void shouldCreateUserWhenGithubIdDoesNotExist() {
        when(userRepository.findByGithubId(GITHUB_ID)).thenReturn(Optional.empty());
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User result = userWriter.createOrUpdate(GITHUB_ID, "breno", "Breno", "https://avatar/new");

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(captor.capture());
        User saved = captor.getValue();

        assertThat(saved.getGithubId()).isEqualTo(GITHUB_ID);
        assertThat(saved.getUsername()).isEqualTo("breno");
        assertThat(saved.getName()).isEqualTo("Breno");
        assertThat(saved.getAvatarUrl()).isEqualTo("https://avatar/new");
        assertThat(saved.getCreatedAt()).isEqualTo(NOW);
        assertThat(saved.getLastLoginAt()).isEqualTo(NOW);
        assertThat(result).isSameAs(saved);
    }

    @Test
    void shouldUpdateProfileWhenUserAlreadyExists() {
        Instant firstLogin = Instant.parse("2026-01-01T10:00:00Z");
        User existing = new User(GITHUB_ID, "old-name", "Old Name", "https://avatar/old", firstLogin);
        var originalCreatedAt = existing.getCreatedAt();
        when(userRepository.findByGithubId(GITHUB_ID)).thenReturn(Optional.of(existing));

        User result = userWriter.createOrUpdate(GITHUB_ID, "breno", "Breno", "https://avatar/new");

        assertThat(result).isSameAs(existing);
        assertThat(existing.getUsername()).isEqualTo("breno");
        assertThat(existing.getName()).isEqualTo("Breno");
        assertThat(existing.getAvatarUrl()).isEqualTo("https://avatar/new");
        assertThat(existing.getGithubId()).isEqualTo(GITHUB_ID);
        assertThat(existing.getCreatedAt()).isEqualTo(originalCreatedAt).isEqualTo(firstLogin);
        assertThat(existing.getLastLoginAt()).isEqualTo(NOW);
        verify(userRepository, never()).saveAndFlush(any());
    }
}