package io.github.obrenoxs.chamaodev.user.service;

import io.github.obrenoxs.chamaodev.user.entity.User;
import io.github.obrenoxs.chamaodev.user.repository.UserRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Component
public class UserWriter {

    private final UserRepository userRepository;
    private final Clock clock;

    public UserWriter(UserRepository userRepository, Clock clock) {
        this.userRepository = userRepository;
        this.clock = clock;
    }

    @Transactional
    public User createOrUpdate(Long githubId, String username, String name, String avatarUrl) {
        Instant now = clock.instant();
        return userRepository.findByGithubId(githubId)
                .map(existing -> {
                    existing.updateProfile(username, name, avatarUrl, now);
                    return existing;
                })
                .orElseGet(() -> userRepository.saveAndFlush(new User(githubId, username, name, avatarUrl, now)));
    }
}