package io.github.obrenoxs.chamaodev.authentication.service;

import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import io.github.obrenoxs.chamaodev.authentication.service.RefreshTokenService.IssuedToken;
import io.github.obrenoxs.chamaodev.authentication.service.RefreshTokenService.Rotation;
import io.github.obrenoxs.chamaodev.user.entity.User;
import io.github.obrenoxs.chamaodev.user.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class RefreshTokenIntegrationTest extends IntegrationTestBase {

    private static final long GITHUB_ID_A = 9_100_001L;
    private static final long GITHUB_ID_B = 9_100_002L;
    private static final int THREADS = 6;

    @Autowired
    private RefreshTokenService service;

    @Autowired
    private UserService userService;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from app_user where github_id in (?, ?)", GITHUB_ID_A, GITHUB_ID_B);
    }

    @Test
    void issue_shouldPersistOnlyTheHashAndExpireInFourteenDays() {
        User user = createUser(GITHUB_ID_A);

        IssuedToken issued = service.issue(user);

        List<String> hashes = jdbc.queryForList(
                "select token_hash from refresh_token where user_id = ?", String.class, user.getId());
        assertThat(hashes).containsExactly(TokenHashes.sha256(issued.value()));
        assertThat(hashes.get(0)).isNotEqualTo(issued.value());

        Instant storedExpiry = jdbc.queryForObject(
                "select expires_at from refresh_token where user_id = ?", OffsetDateTime.class, user.getId()).toInstant();
        assertThat(Duration.between(Instant.now().plus(Duration.ofDays(14)), storedExpiry).abs())
                .isLessThan(Duration.ofMinutes(1));
        assertThat(issued.value()).hasSize(43);
    }

    @Test
    void rotate_shouldRevokeTheOldTokenAndActivateTheNewOne() {
        User user = createUser(GITHUB_ID_A);
        IssuedToken first = service.issue(user);

        Optional<Rotation> rotation = service.rotate(first.value());

        assertThat(rotation).isPresent();
        assertThat(rotation.get().userId()).isEqualTo(user.getId());
        assertThat(isRevoked(first.value())).isTrue();
        assertThat(isRevoked(rotation.get().token().value())).isFalse();
        assertThat(activeCount(user.getId())).isEqualTo(1);
    }

    @Test
    void rotate_shouldReturnEmptyForUnknownBlankAndNullTokens() {
        User user = createUser(GITHUB_ID_A);
        service.issue(user);

        assertThat(service.rotate("unknown-token")).isEmpty();
        assertThat(service.rotate("")).isEmpty();
        assertThat(service.rotate(null)).isEmpty();

        assertThat(activeCount(user.getId())).isEqualTo(1);
    }

    @Test
    void rotate_shouldRevokeAllTokensAndPersistWhenARevokedTokenIsReused() {
        User user = createUser(GITHUB_ID_A);
        IssuedToken first = service.issue(user);
        Rotation second = service.rotate(first.value()).orElseThrow();
        service.issue(user);
        assertThat(activeCount(user.getId())).isEqualTo(2);

        Optional<Rotation> reuse = service.rotate(first.value());

        assertThat(reuse).isEmpty();
        assertThat(activeCount(user.getId())).isZero();
        assertThat(isRevoked(second.token().value())).isTrue();
    }

    @Test
    void rotate_shouldNotAffectAnotherUserWhenReuseIsDetected() {
        User attacked = createUser(GITHUB_ID_A);
        User bystander = createUser(GITHUB_ID_B);
        IssuedToken stolen = service.issue(attacked);
        service.rotate(stolen.value());
        service.issue(bystander);

        service.rotate(stolen.value());

        assertThat(activeCount(attacked.getId())).isZero();
        assertThat(activeCount(bystander.getId())).isEqualTo(1);
    }

    @Test
    void rotate_shouldRejectExpiredTokenWithoutRevokingTheOthers() {
        User user = createUser(GITHUB_ID_A);
        String expiredRaw = "expired-raw-token";
        insertToken(user.getId(), expiredRaw, Instant.now().minusSeconds(60));
        service.issue(user);

        assertThat(service.rotate(expiredRaw)).isEmpty();

        assertThat(activeCount(user.getId())).isEqualTo(2);
    }

    @Test
    void rotate_shouldAllowExactlyOneWinnerWhenTheSameTokenIsUsedConcurrently() throws Exception {
        User user = createUser(GITHUB_ID_A);
        IssuedToken token = service.issue(user);

        CyclicBarrier barrier = new CyclicBarrier(THREADS);
        ExecutorService executor = Executors.newFixedThreadPool(THREADS);
        try {
            List<Future<Optional<Rotation>>> futures = new ArrayList<>();
            for (int i = 0; i < THREADS; i++) {
                Callable<Optional<Rotation>> task = () -> {
                    barrier.await(10, TimeUnit.SECONDS);
                    return service.rotate(token.value());
                };
                futures.add(executor.submit(task));
            }

            int winners = 0;
            for (Future<Optional<Rotation>> future : futures) {
                if (future.get(30, TimeUnit.SECONDS).isPresent()) {
                    winners++;
                }
            }

            assertThat(winners).isEqualTo(1);
            assertThat(activeCount(user.getId())).isZero();
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void revoke_shouldBeIdempotent() {
        User user = createUser(GITHUB_ID_A);
        IssuedToken token = service.issue(user);

        service.revoke(token.value());
        service.revoke(token.value());
        service.revoke("unknown-token");
        service.revoke(null);

        assertThat(isRevoked(token.value())).isTrue();
        assertThat(activeCount(user.getId())).isZero();
    }

    @Test
    void deletingTheUser_shouldDeleteTheirTokens() {
        User user = createUser(GITHUB_ID_A);
        service.issue(user);
        service.issue(user);

        jdbc.update("delete from app_user where id = ?", user.getId());

        Integer remaining = jdbc.queryForObject(
                "select count(*) from refresh_token where user_id = ?", Integer.class, user.getId());
        assertThat(remaining).isZero();
    }

    @Test
    void purgeExpired_shouldDeleteOnlyExpiredTokens() {
        User user = createUser(GITHUB_ID_A);
        insertToken(user.getId(), "expired-one", Instant.now().minusSeconds(3600));
        insertToken(user.getId(), "expired-two", Instant.now().minusSeconds(1));
        IssuedToken active = service.issue(user);
        IssuedToken revokedButValid = service.issue(user);
        service.revoke(revokedButValid.value());

        int deleted = service.purgeExpired();

        assertThat(deleted).isEqualTo(2);
        List<String> remaining = jdbc.queryForList(
                "select token_hash from refresh_token where user_id = ?", String.class, user.getId());
        assertThat(remaining).containsExactlyInAnyOrder(
                TokenHashes.sha256(active.value()), TokenHashes.sha256(revokedButValid.value()));
    }

    @Test
    void purgeExpired_shouldDoNothingWhenNothingHasExpired() {
        User user = createUser(GITHUB_ID_A);
        service.issue(user);

        assertThat(service.purgeExpired()).isZero();
        assertThat(activeCount(user.getId())).isEqualTo(1);
    }

    private User createUser(long githubId) {
        return userService.upsert(githubId, "user-" + githubId, "User " + githubId, null);
    }

    private int activeCount(Long userId) {
        Integer count = jdbc.queryForObject(
                "select count(*) from refresh_token where user_id = ? and revoked_at is null", Integer.class, userId);
        return count == null ? 0 : count;
    }

    private boolean isRevoked(String rawToken) {
        Integer revoked = jdbc.queryForObject(
                "select count(*) from refresh_token where token_hash = ? and revoked_at is not null",
                Integer.class, TokenHashes.sha256(rawToken));
        return revoked != null && revoked == 1;
    }

    private void insertToken(Long userId, String rawToken, Instant expiresAt) {
        jdbc.update("insert into refresh_token (user_id, token_hash, expires_at) values (?, ?, ?)",
                userId, TokenHashes.sha256(rawToken), OffsetDateTime.ofInstant(expiresAt, ZoneOffset.UTC));
    }
}
