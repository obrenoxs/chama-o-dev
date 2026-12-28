package io.github.obrenoxs.chamaodev.authentication.service;

import io.github.obrenoxs.chamaodev.authentication.config.AppSecurityProperties;
import io.github.obrenoxs.chamaodev.authentication.entity.RefreshToken;
import io.github.obrenoxs.chamaodev.authentication.repository.RefreshTokenRepository;
import io.github.obrenoxs.chamaodev.authentication.service.RefreshTokenService.IssuedToken;
import io.github.obrenoxs.chamaodev.authentication.service.RefreshTokenService.Rotation;
import io.github.obrenoxs.chamaodev.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    private static final Duration REFRESH_TTL = Duration.ofDays(14);
    private static final Long USER_ID = 42L;
    private static final String RAW_TOKEN = "raw-token-sent-by-the-client";

    private final Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);

    @Mock
    private RefreshTokenRepository repository;

    private RefreshTokenService service;
    private User user;

    @BeforeEach
    void setUp() {
        AppSecurityProperties properties = new AppSecurityProperties(
                "chama-o-dev", "unused-in-this-test", Duration.ofMinutes(15), REFRESH_TTL, true);
        service = new RefreshTokenService(repository, properties, Clock.fixed(now, ZoneOffset.UTC));
        user = new User(1001L, "breno", "Breno", null);
        ReflectionTestUtils.setField(user, "id", USER_ID);
    }

    @Test
    void issue_shouldStoreOnlyTheHashAndExpireInFourteenDays() {
        IssuedToken issued = service.issue(user);

        RefreshToken saved = savedToken();
        assertThat(saved.getTokenHash()).isEqualTo(TokenHashes.sha256(issued.value()));
        assertThat(saved.getTokenHash()).isNotEqualTo(issued.value());
        assertThat(saved.getExpiresAt()).isEqualTo(now.plus(REFRESH_TTL));
        assertThat(issued.expiresAt()).isEqualTo(now.plus(REFRESH_TTL));
        assertThat(saved.getUser()).isSameAs(user);
    }

    @Test
    void issue_shouldGenerateTokensOf43CharactersThatDiffer() {
        IssuedToken first = service.issue(user);
        IssuedToken second = service.issue(user);

        assertThat(first.value()).hasSize(43).matches("[A-Za-z0-9_-]+");
        assertThat(second.value()).hasSize(43);
        assertThat(first.value()).isNotEqualTo(second.value());
    }

    @Test
    void issuedToken_shouldNotExposeTheValueInToString() {
        IssuedToken issued = service.issue(user);

        assertThat(issued.toString()).doesNotContain(issued.value());
    }

    @Test
    void rotate_shouldRevokeTheOldTokenAndIssueANewOne() {
        RefreshToken current = storedToken(now.plus(Duration.ofDays(1)));
        when(repository.findByTokenHash(TokenHashes.sha256(RAW_TOKEN))).thenReturn(Optional.of(current));
        when(repository.revokeIfActive(current.getId(), now)).thenReturn(1);

        Optional<Rotation> rotation = service.rotate(RAW_TOKEN);

        assertThat(rotation).isPresent();
        assertThat(rotation.get().userId()).isEqualTo(USER_ID);
        assertThat(rotation.get().username()).isEqualTo("breno");
        assertThat(rotation.get().token().value()).isNotEqualTo(RAW_TOKEN).hasSize(43);
        assertThat(savedToken().getTokenHash()).isEqualTo(TokenHashes.sha256(rotation.get().token().value()));
        verify(repository, never()).revokeAllByUserId(anyLong(), any());
    }

    @Test
    @SuppressWarnings("DataFlowIssue")
    void rotate_shouldReturnEmptyWithoutTouchingTheDatabaseForNullOrBlankTokens() {
        assertThat(service.rotate(null)).isEmpty();
        assertThat(service.rotate("")).isEmpty();
        assertThat(service.rotate("   ")).isEmpty();

        verifyNoInteractions(repository);
    }

    @Test
    void rotate_shouldReturnEmptyForUnknownTokenWithoutRevokingAnything() {
        when(repository.findByTokenHash(TokenHashes.sha256(RAW_TOKEN))).thenReturn(Optional.empty());

        assertThat(service.rotate(RAW_TOKEN)).isEmpty();

        verify(repository).findByTokenHash(TokenHashes.sha256(RAW_TOKEN));
        verifyNoMoreInteractions(repository);
    }

    @Test
    void rotate_shouldRevokeAllTokensOfTheUserWhenARevokedTokenIsReused() {
        RefreshToken revoked = storedToken(now.plus(Duration.ofDays(1)));
        ReflectionTestUtils.setField(revoked, "revokedAt", now.minusSeconds(60));
        when(repository.findByTokenHash(TokenHashes.sha256(RAW_TOKEN))).thenReturn(Optional.of(revoked));

        assertThat(service.rotate(RAW_TOKEN)).isEmpty();

        verify(repository).revokeAllByUserId(USER_ID, now);
        verify(repository, never()).save(any());
    }

    @Test
    void rotate_shouldTreatLosingTheRaceAsReuse() {
        RefreshToken current = storedToken(now.plus(Duration.ofDays(1)));
        when(repository.findByTokenHash(TokenHashes.sha256(RAW_TOKEN))).thenReturn(Optional.of(current));
        when(repository.revokeIfActive(current.getId(), now)).thenReturn(0);

        assertThat(service.rotate(RAW_TOKEN)).isEmpty();

        verify(repository).revokeAllByUserId(USER_ID, now);
        verify(repository, never()).save(any());
    }

    @Test
    void rotate_shouldRejectExpiredTokenWithoutRevokingOthers() {
        RefreshToken expired = storedToken(now.minusSeconds(1));
        when(repository.findByTokenHash(TokenHashes.sha256(RAW_TOKEN))).thenReturn(Optional.of(expired));

        assertThat(service.rotate(RAW_TOKEN)).isEmpty();

        verify(repository, never()).revokeIfActive(anyLong(), any());
        verify(repository, never()).revokeAllByUserId(anyLong(), any());
        verify(repository, never()).save(any());
    }

    @Test
    void rotate_shouldRejectTokenAtTheExactInstantOfExpiry() {
        RefreshToken atTheLimit = storedToken(now);
        when(repository.findByTokenHash(TokenHashes.sha256(RAW_TOKEN))).thenReturn(Optional.of(atTheLimit));

        assertThat(service.rotate(RAW_TOKEN)).isEmpty();

        verify(repository, never()).revokeIfActive(anyLong(), any());
    }

    @Test
    void rotate_shouldAcceptTokenOneSecondBeforeExpiry() {
        RefreshToken almostExpired = storedToken(now.plusSeconds(1));
        when(repository.findByTokenHash(TokenHashes.sha256(RAW_TOKEN))).thenReturn(Optional.of(almostExpired));
        when(repository.revokeIfActive(almostExpired.getId(), now)).thenReturn(1);

        assertThat(service.rotate(RAW_TOKEN)).isPresent();
    }

    @Test
    @SuppressWarnings("DataFlowIssue")
    void revoke_shouldIgnoreNullAndBlankTokens() {
        service.revoke(null);
        service.revoke(" ");

        verifyNoInteractions(repository);
    }

    @Test
    void revoke_shouldDoNothingForUnknownToken() {
        when(repository.findByTokenHash(TokenHashes.sha256(RAW_TOKEN))).thenReturn(Optional.empty());

        service.revoke(RAW_TOKEN);

        verify(repository, never()).revokeIfActive(anyLong(), any());
    }

    @Test
    void revoke_shouldRevokeAKnownToken() {
        RefreshToken current = storedToken(now.plus(Duration.ofDays(1)));
        when(repository.findByTokenHash(TokenHashes.sha256(RAW_TOKEN))).thenReturn(Optional.of(current));

        service.revoke(RAW_TOKEN);

        verify(repository).revokeIfActive(current.getId(), now);
        verify(repository, never()).revokeAllByUserId(anyLong(), any());
    }

    @Test
    void purgeExpired_shouldDeleteTokensExpiredUpToNow() {
        when(repository.deleteExpired(now)).thenReturn(3);

        assertThat(service.purgeExpired()).isEqualTo(3);

        verify(repository).deleteExpired(now);
        verifyNoMoreInteractions(repository);
    }

    private RefreshToken storedToken(Instant expiresAt) {
        RefreshToken token = new RefreshToken(user, TokenHashes.sha256(RAW_TOKEN), expiresAt);
        ReflectionTestUtils.setField(token, "id", 7L);
        return token;
    }

    private RefreshToken savedToken() {
        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(repository, atLeastOnce()).save(captor.capture());
        return captor.getValue();
    }
}
