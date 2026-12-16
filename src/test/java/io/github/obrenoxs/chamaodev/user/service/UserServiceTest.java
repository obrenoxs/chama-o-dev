package io.github.obrenoxs.chamaodev.user.service;

import io.github.obrenoxs.chamaodev.user.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {

    private static final Long GITHUB_ID = 987L;

    @Mock
    private UserWriter userWriter;

    @InjectMocks
    private UserService userService;

    private final User user = new User(GITHUB_ID, "breno", "Breno", "https://avatar");

    @Test
    void shouldCallWriterOnlyOnceWhenThereIsNoConflict() {
        when(userWriter.createOrUpdate(GITHUB_ID, "breno", "Breno", "https://avatar")).thenReturn(user);

        User result = userService.upsert(GITHUB_ID, "breno", "Breno", "https://avatar");

        assertThat(result).isSameAs(user);
        verify(userWriter, times(1)).createOrUpdate(GITHUB_ID, "breno", "Breno", "https://avatar");
    }

    @Test
    void shouldRetryOnceWhenUniqueViolationHappens() {
        when(userWriter.createOrUpdate(GITHUB_ID, "breno", "Breno", "https://avatar"))
                .thenThrow(new DataIntegrityViolationException("duplicate github_id"))
                .thenReturn(user);

        User result = userService.upsert(GITHUB_ID, "breno", "Breno", "https://avatar");

        assertThat(result).isSameAs(user);
        verify(userWriter, times(2)).createOrUpdate(GITHUB_ID, "breno", "Breno", "https://avatar");
    }

    @Test
    void shouldPropagateExceptionWhenRetryAlsoFails() {
        when(userWriter.createOrUpdate(GITHUB_ID, "breno", "Breno", "https://avatar"))
                .thenThrow(new DataIntegrityViolationException("first"))
                .thenThrow(new DataIntegrityViolationException("second"));

        assertThatThrownBy(() -> userService.upsert(GITHUB_ID, "breno", "Breno", "https://avatar"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessage("second");

        verify(userWriter, times(2)).createOrUpdate(GITHUB_ID, "breno", "Breno", "https://avatar");
    }

    @Test
    void shouldNotRetryOnOtherExceptions() {
        when(userWriter.createOrUpdate(GITHUB_ID, "breno", "Breno", "https://avatar"))
                .thenThrow(new IllegalStateException("boom"));

        assertThatThrownBy(() -> userService.upsert(GITHUB_ID, "breno", "Breno", "https://avatar"))
                .isInstanceOf(IllegalStateException.class);

        verify(userWriter, times(1)).createOrUpdate(GITHUB_ID, "breno", "Breno", "https://avatar");
    }
}