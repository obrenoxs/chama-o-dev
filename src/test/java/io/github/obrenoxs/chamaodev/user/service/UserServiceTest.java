package io.github.obrenoxs.chamaodev.user.service;

import io.github.obrenoxs.chamaodev.shared.exception.BusinessException;
import io.github.obrenoxs.chamaodev.user.dto.UserResponse;
import io.github.obrenoxs.chamaodev.user.dto.UserSummaryResponse;
import io.github.obrenoxs.chamaodev.user.entity.User;
import io.github.obrenoxs.chamaodev.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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

    @Test
    void findByUsername_shouldReturnTheSummaryWithoutGithubId() {
        User user = new User(321L, "breno", "Breno", "https://avatar/1");
        when(userRepository.findFirstByUsernameIgnoreCaseOrderByLastLoginAtDesc("Breno")).thenReturn(Optional.of(user));

        UserSummaryResponse response = userService.findByUsername("Breno");

        assertThat(response.username()).isEqualTo("breno");
        assertThat(response.name()).isEqualTo("Breno");
        assertThat(response.avatarUrl()).isEqualTo("https://avatar/1");
    }

    @Test
    void findByUsername_shouldAnswer404WhenTheUsernameDoesNotExist() {
        when(userRepository.findFirstByUsernameIgnoreCaseOrderByLastLoginAtDesc("ninguem")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.findByUsername("ninguem"))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(ex.getCode()).isEqualTo("USER_NOT_FOUND");
                });
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "a b", "a_b", "-.-", "breno%", "breno'; drop table app_user;--", "ünï", "a/b", "a..b",
            "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"})
    void findByUsername_shouldAnswer404WithoutTouchingTheDatabaseForNamesOutsideTheGitHubPattern(String username) {
        assertThatThrownBy(() -> userService.findByUsername(username))
                .isInstanceOfSatisfying(BusinessException.class, ex -> assertThat(ex.getCode()).isEqualTo("USER_NOT_FOUND"));
        verifyNoInteractions(userRepository);
    }

    @Test
    void findByUsername_shouldAcceptAnExactly39CharacterName() {
        String name = "a".repeat(39);
        when(userRepository.findFirstByUsernameIgnoreCaseOrderByLastLoginAtDesc(name))
                .thenReturn(Optional.of(new User(1L, name, null, null)));

        assertThat(userService.findByUsername(name).username()).isEqualTo(name);
    }

    @Test
    void delete_shouldDeleteWhenTheUsernameMatchesIgnoringCaseAndSpaces() {
        User account = new User(GITHUB_ID, "Breno", "Breno", null);
        when(userRepository.findById(5L)).thenReturn(Optional.of(account));

        userService.delete(5L, "  bRENO ");

        verify(userRepository).delete(account);
    }

    @Test
    void delete_shouldRefuseAndDeleteNothingWhenTheConfirmationDoesNotMatch() {
        when(userRepository.findById(5L)).thenReturn(Optional.of(new User(GITHUB_ID, "breno", "Breno", null)));

        assertThatThrownBy(() -> userService.delete(5L, "outra-pessoa"))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
                    assertThat(ex.getCode()).isEqualTo("ACCOUNT_DELETION_NOT_CONFIRMED");
                });
        verify(userRepository, never()).delete(any(User.class));
    }

    @Test
    void delete_shouldRefuseANullConfirmation() {
        when(userRepository.findById(5L)).thenReturn(Optional.of(new User(GITHUB_ID, "breno", "Breno", null)));

        assertThatThrownBy(() -> userService.delete(5L, null))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo("ACCOUNT_DELETION_NOT_CONFIRMED"));
    }

    @Test
    void delete_shouldAnswer404WhenTheAccountDoesNotExist() {
        when(userRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.delete(5L, "breno"))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(ex.getCode()).isEqualTo("USER_NOT_FOUND");
                });
        verify(userRepository, never()).delete(any(User.class));
    }
}
