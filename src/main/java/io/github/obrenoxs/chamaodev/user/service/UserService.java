package io.github.obrenoxs.chamaodev.user.service;

import io.github.obrenoxs.chamaodev.user.entity.User;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserWriter userWriter;

    public UserService(UserWriter userWriter) {
        this.userWriter = userWriter;
    }

    public User upsert(Long githubId, String username, String name, String avatarUrl) {
        try {
            return userWriter.createOrUpdate(githubId, username, name, avatarUrl);
        } catch (DataIntegrityViolationException ex) {
            return userWriter.createOrUpdate(githubId, username, name, avatarUrl);
        }
    }
}