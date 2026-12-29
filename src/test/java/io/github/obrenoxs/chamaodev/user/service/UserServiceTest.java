package io.github.obrenoxs.chamaodev.user.service;

import io.github.obrenoxs.chamaodev.shared.exception.BusinessException;
import io.github.obrenoxs.chamaodev.user.dto.UserResponse;
import io.github.obrenoxs.chamaodev.user.entity.User;
import io.github.obrenoxs.chamaodev.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;

import java.util.Optional;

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

    @Mock
    private UserRepository userRepository;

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

    @Test
    void shouldReturnUserResponseWhenUserExists() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        UserResponse response = userService.findById(1L);

        assertThat(response.githubId()).isEqualTo(GITHUB_ID);
        assertThat(response.username()).isEqualTo("breno");
        assertThat(response.avatarUrl()).isEqualTo("https://avatar");
        assertThat(response.name()).isEqualTo("Breno");
    }

    @Test
    void shouldThrowNotFoundWhenUserDoesNotExist() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.findById(99L))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(ex.getCode()).isEqualTo("USER_NOT_FOUND");
                });
    }

    @Test
    void requireUser_shouldReturnTheEntityWhenItExists() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        assertThat(userService.requireUser(1L)).isSameAs(user);
    }

    @Test
    void requireUser_shouldAnswerInvalidTokenWhenTheAccountNoLongerExists() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.requireUser(99L))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
                    assertThat(ex.getCode()).isEqualTo("INVALID_TOKEN");
                });
    }
}
