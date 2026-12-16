package io.github.obrenoxs.chamaodev.user.service;

import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import io.github.obrenoxs.chamaodev.user.entity.User;
import io.github.obrenoxs.chamaodev.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class UserUpsertIntegrationTest extends IntegrationTestBase {

    private static final Long GITHUB_ID = 987L;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserService userService;

    @BeforeEach
    void cleanDatabase() {
        userRepository.deleteAll();
    }

    @Test
    void shouldRejectSecondUserWithSameGithubId() {
        userRepository.saveAndFlush(new User(GITHUB_ID, "first", "First", null));

        assertThatThrownBy(() ->
                userRepository.saveAndFlush(new User(GITHUB_ID, "second", "Second", null)))
                .isInstanceOf(DataIntegrityViolationException.class);

        assertThat(userRepository.count()).isEqualTo(1);
    }

    @Test
    void shouldEndWithSingleUserWhenManyFirstLoginsRunAtTheSameTime() throws Exception {
        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CyclicBarrier startTogether = new CyclicBarrier(threads);

        try {
            List<Future<User>> results = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                int n = i;
                results.add(pool.submit(() -> {
                    startTogether.await(5, TimeUnit.SECONDS);
                    return userService.upsert(GITHUB_ID, "user-" + n, "User " + n, null);
                }));
            }
            for (Future<User> result : results) {
                assertThat(result.get(10, TimeUnit.SECONDS)).isNotNull();
            }
        } finally {
            pool.shutdownNow();
        }

        assertThat(userRepository.count()).isEqualTo(1);
        assertThat(userRepository.findByGithubId(GITHUB_ID)).isPresent();
    }
}