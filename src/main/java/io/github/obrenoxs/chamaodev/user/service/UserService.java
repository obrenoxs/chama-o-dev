package io.github.obrenoxs.chamaodev.user.service;

import io.github.obrenoxs.chamaodev.shared.exception.BusinessException;
import io.github.obrenoxs.chamaodev.user.dto.UserResponse;
import io.github.obrenoxs.chamaodev.user.entity.User;
import io.github.obrenoxs.chamaodev.user.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserWriter userWriter;
    private final UserRepository userRepository;

    public UserService(UserWriter userWriter, UserRepository userRepository) {
        this.userWriter = userWriter;
        this.userRepository = userRepository;
    }

    public User upsert(Long githubId, String username, String name, String avatarUrl) {
        try {
            return userWriter.createOrUpdate(githubId, username, name, avatarUrl);
        } catch (DataIntegrityViolationException ex) {
            return userWriter.createOrUpdate(githubId, username, name, avatarUrl);
        }
    }

    public User requireUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Token ausente ou inválido."));
    }

    public UserResponse findById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Este perfil não existe"));

        return entityToDto(user);
    }

    private UserResponse entityToDto(User user) {
        return new UserResponse(
                user.getGithubId(), user.getUsername(), user.getAvatarUrl(), user.getName()
        );
    }
}