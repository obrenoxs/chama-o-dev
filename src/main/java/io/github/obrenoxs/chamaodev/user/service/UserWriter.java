package io.github.obrenoxs.chamaodev.user.service;

import io.github.obrenoxs.chamaodev.user.entity.User;
import io.github.obrenoxs.chamaodev.user.repository.UserRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class UserWriter {

    private final UserRepository userRepository;

    public UserWriter(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public User createOrUpdate(Long githubId, String username, String name, String avatarUrl) {
        return userRepository.findByGithubId(githubId)
                .map(existing -> {
                    existing.updateProfile(username, name, avatarUrl);
                    return existing;
                })
                .orElseGet(() -> userRepository.saveAndFlush(new User(githubId, username, name, avatarUrl)));
    }
}